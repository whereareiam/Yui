package me.whereareiam.yui.onboarding.journey;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.annotation.journey.JourneyConfiguration;
import me.whereareiam.yui.api.conversation.Conversation;
import me.whereareiam.yui.api.conversation.ConversationPart;
import me.whereareiam.yui.api.conversation.ConversationService;
import me.whereareiam.yui.api.conversation.config.ConversationOptions;
import me.whereareiam.yui.api.event.conversation.ConversationClosedEvent;
import me.whereareiam.yui.api.journey.JourneyKeys;
import me.whereareiam.yui.api.journey.JourneyService;
import me.whereareiam.yui.api.journey.definition.JourneyConfigurationDefinition;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.model.config.Conversations;
import me.whereareiam.yui.api.model.journey.session.JourneyPosition;
import me.whereareiam.yui.api.model.journey.session.JourneySession;
import me.whereareiam.yui.api.model.journey.session.JourneySessionRequest;
import me.whereareiam.yui.api.service.FluctlightService;
import me.whereareiam.yui.api.type.journey.JourneyStatus;
import me.whereareiam.yui.onboarding.message.GeneratedJourneyMessages;
import me.whereareiam.yui.onboarding.message.JourneyMessages;
import me.whereareiam.yui.onboarding.model.OnboardingSettings;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * The journey {@code onboarding}: welcome (the primary language), languages (the others) and end, in a conversation
 * of the purpose {@code onboarding}. The conversation stays open while the member verifies and closes when the
 * journey ends; when it closes before, deleted by hand, the journey ends with it. After a restart the plugin takes up
 * its conversations as it starts ({@link #takeUp()}), and each journey is rebuilt from the member's conversation and
 * the step's message already in it.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@JourneyConfiguration(journeyId = OnboardingJourneys.ID)
public class OnboardingJourneys implements JourneyConfigurationDefinition {
	/**
	 * The journey's id and the conversation's purpose.
	 */
	public static final String ID = "onboarding";

	private static final Set<JourneyStatus> ACTIVE = EnumSet.of(JourneyStatus.RUNNING, JourneyStatus.WAITING);
	private static final JourneyMessages MESSAGES = new GeneratedJourneyMessages();
	private static final int STEP_MESSAGE_SEARCH = 25;

	private final JourneyService journeys;
	private final ConversationService conversations;
	private final FluctlightService fluctlights;
	private final ObjectProvider<OnboardingSettings> settings;
	private final TextService texts;
	private volatile CompletableFuture<?> takenUp = CompletableFuture.completedFuture(null);

	public boolean isRunning(long member) {
		return session(member).isPresent();
	}

	/**
	 * @return where the member's onboarding stands, also one waiting to resume after a restart
	 */
	public Optional<JourneyPosition> position(long member) {
		return journeys.position(ID, member);
	}

	@Override
	public CompletableFuture<Optional<JourneySessionRequest<?>>> resume(JourneyPosition position) {
		long member = position.getParticipantId();
		Fluctlight fluctlight = fluctlights.get(member).orElse(null);
		if (fluctlight == null) {
			log.info("[Onboarding] {} is no longer known to Yui; their onboarding ends", member);
			return CompletableFuture.completedFuture(Optional.empty());
		}

		log.info("[Onboarding] Rebuilding the onboarding of {} ({}) at the step {}", fluctlight.getName(), member, position.getStepId());

		return takenUp.thenCompose(ignored -> conversation(member, fluctlight))
				.thenCompose(conversation -> stepMessage(conversation).thenApply(message -> {
					OnboardingState state = new OnboardingState(member, conversation, null);
					state.setMessage(message);

					JourneySessionRequest<?> request = JourneySessionRequest.builder(ID, member, OnboardingState.class, state).build();

					return Optional.<JourneySessionRequest<?>>of(request);
				}));
	}

	/**
	 * Takes up the onboarding conversations that were open when Yui stopped, before the journeys are rebuilt in them.
	 */
	public void takeUp() {
		takenUp = conversations.resume(ID, stored -> ConversationOptions.builder().close(close()).build());
	}

	/**
	 * Puts a step's content on the member's onboarding message, sending it first when no step has.
	 *
	 * @return false when the member is not in onboarding
	 */
	public CompletableFuture<Boolean> show(long member, MessageEmbed content, List<ActionRow> components) {
		OnboardingState state = session(member).map(JourneySession::getState).orElse(null);
		if (state == null) return CompletableFuture.completedFuture(false);

		Message message = state.getMessage();
		CompletableFuture<Message> shown = message == null
				? state.getConversation().getChannel().sendMessageEmbeds(content).setComponents(components).submit()
				: message.editMessageEmbeds(content).setComponents(components).submit();

		return shown.thenApply(sent -> {
			state.setMessage(sent);
			return true;
		});
	}

	/**
	 * Opens the conversation and starts the journey in it.
	 *
	 * @return whether it started; false when Yui does not know the member or no conversation opened
	 */
	public CompletableFuture<Boolean> start(long member, @Nullable Long initiator) {
		Fluctlight fluctlight = fluctlights.get(member).orElse(null);
		if (fluctlight == null) return CompletableFuture.completedFuture(false);

		return conversation(member, fluctlight)
				.thenApply(conversation -> {
					begin(member, conversation, initiator);
					return true;
				})
				.exceptionally(error -> {
					log.warn("[Onboarding] No conversation for {}: {}", member, error.getMessage());
					return false;
				});
	}

	/**
	 * Ends the member's onboarding, if one runs.
	 *
	 * @return whether one ran
	 */
	public boolean cancel(long member) {
		return session(member).map(session -> journeys.cancel(session.getId())).orElse(false);
	}

	@EventListener
	public void onConversationClosed(ConversationClosedEvent event) {
		Conversation conversation = event.getConversation();
		if (!ID.equals(conversation.getPurpose())) return;

		conversation.people(ConversationPart.MEMBER).forEach(this::cancel);
	}

	// The member's open onboarding conversation, or a new one.
	private CompletableFuture<Conversation> conversation(long member, Fluctlight fluctlight) {
		return conversations.find(member, ID)
				.map(CompletableFuture::completedFuture)
				.orElseGet(() -> conversations.open(ID, List.of(member), options(fluctlight)));
	}

	private void begin(long member, Conversation conversation, @Nullable Long initiator) {
		OnboardingState state = new OnboardingState(member, conversation, initiator);

		journeys.start(JourneySessionRequest.builder(ID, member, OnboardingState.class, state).build());
	}

	// The step's message: Yui's latest message in the conversation that carries buttons, or none, and the step sends one.
	private CompletableFuture<Message> stepMessage(Conversation conversation) {
		long self = conversation.getChannel().getJDA().getSelfUser().getIdLong();

		return conversation.getChannel().getHistory().retrievePast(STEP_MESSAGE_SEARCH).submit()
				.thenApply(messages -> messages.stream()
						.filter(message -> message.getAuthor().getIdLong() == self && !message.getComponents().isEmpty())
						.findFirst()
						.orElse(null));
	}

	private ConversationOptions options(Fluctlight fluctlight) {
		String name = texts.resolve(MESSAGES.conversation().name(fluctlight.getName()), fluctlight);
		String message = texts.resolve(MESSAGES.conversation().message(fluctlight.getAsMention()), fluctlight);

		return ConversationOptions.builder()
				.texts(new ConversationOptions.Texts(name, message))
				.close(close())
				.build();
	}

	// Open while the member verifies, however long: the journey closes it when it ends, the deadline included.
	private static Conversations.Close close() {
		return new Conversations.Close();
	}

	private Optional<JourneySession<OnboardingState>> session(long member) {
		return journeys.find(ID, member, ACTIVE, OnboardingState.class);
	}
}
