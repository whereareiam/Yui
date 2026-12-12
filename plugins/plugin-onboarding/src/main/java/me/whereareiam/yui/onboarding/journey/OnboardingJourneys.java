package me.whereareiam.yui.onboarding.journey;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.annotation.journey.JourneyConfiguration;
import me.whereareiam.yui.api.conversation.Conversation;
import me.whereareiam.yui.api.conversation.ConversationService;
import me.whereareiam.yui.api.conversation.config.ConversationOptions;
import me.whereareiam.yui.api.event.journey.step.JourneyStepEnteredEvent;
import me.whereareiam.yui.api.journey.JourneyKeys;
import me.whereareiam.yui.api.journey.JourneyService;
import me.whereareiam.yui.api.journey.definition.JourneyConfigurationDefinition;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.model.config.Conversations;
import me.whereareiam.yui.api.model.journey.JourneyPolicyDecision;
import me.whereareiam.yui.api.model.journey.JourneyStepContext;
import me.whereareiam.yui.api.model.journey.session.JourneyPosition;
import me.whereareiam.yui.api.model.journey.session.JourneySession;
import me.whereareiam.yui.api.model.journey.session.JourneySessionRequest;
import me.whereareiam.yui.api.service.FluctlightService;
import me.whereareiam.yui.api.type.journey.JourneyStatus;
import me.whereareiam.yui.onboarding.journey.step.EndStep;
import me.whereareiam.yui.onboarding.message.GeneratedJourneyMessages;
import me.whereareiam.yui.onboarding.message.JourneyMessages;
import me.whereareiam.yui.onboarding.model.OnboardingSettings;
import me.whereareiam.yui.onboarding.service.AskedSteps;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.jetbrains.annotations.NotNull;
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
 * of the purpose {@code onboarding}. The conversation closes when the journey ends, and closes on its own as
 * {@code follow-up} says, with its reminders, once the member stops answering; when it closes before the journey
 * ends, the journey ends with it ({@code ConversationListener}). After a restart the plugin takes up its
 * conversations as it starts ({@link #takeUp()}), and each journey is rebuilt from the member's conversation and the
 * step's message already in it. A verified member asked some steps again takes only those and the end, in a
 * conversation that never closes on its own.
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
	private final JourneyClosingTexts closingTexts;
	private final AskedSteps asked;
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

		return takenUp.thenCompose(ignored -> conversation(member, fluctlight, asked.running(member).isEmpty()))
				.thenCompose(conversation -> stepMessage(conversation).thenApply(message -> {
					OnboardingState state = new OnboardingState(member, conversation, null, asked.running(member));
					state.setMessage(message);

					JourneySessionRequest<?> request = JourneySessionRequest.builder(ID, member, OnboardingState.class, state).build();

					return Optional.<JourneySessionRequest<?>>of(request);
				}));
	}

	/**
	 * Takes up the onboarding conversations that were open when Yui stopped, before the journeys are rebuilt in them.
	 */
	public void takeUp() {
		takenUp = conversations.resume(ID, stored -> ConversationOptions.builder()
				.close(close(stored.getPeople().keySet().stream().noneMatch(member -> !asked.running(member).isEmpty())))
				.texts(new ConversationOptions.Texts(null, null, closingTexts))
				.build());
	}

	/**
	 * A verified member asked again takes only the steps they are asked, and the end; anyone else takes every step.
	 */
	@Override
	public @NotNull JourneyPolicyDecision evaluatePolicy(@NotNull String stepId, @NotNull JourneyStepContext<Object> context) {
		if (!(context.state() instanceof OnboardingState state) || !state.isAsking()) return JourneyPolicyDecision.allow();

		boolean taken = EndStep.ID.equals(stepId) || state.getAsked().contains(stepId);

		return taken ? JourneyPolicyDecision.allow() : JourneyPolicyDecision.skip();
	}

	/**
	 * A member entered a step of onboarding, which counts as asked from now on.
	 */
	@EventListener
	public void onEntered(JourneyStepEnteredEvent event) {
		if (ID.equals(event.getSession().getJourneyId())) asked.entered(event.getSession().getParticipantId(), event.getStepId());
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
	 * @param steps the steps a verified member is asked again, or none to onboard in full
	 * @return whether it started; false when Yui does not know the member or no conversation opened
	 */
	public CompletableFuture<Boolean> start(long member, @Nullable Long initiator, @NotNull Set<String> steps) {
		Fluctlight fluctlight = fluctlights.get(member).orElse(null);
		if (fluctlight == null) return CompletableFuture.completedFuture(false);

		return conversation(member, fluctlight, steps.isEmpty())
				.thenApply(conversation -> {
					begin(member, conversation, initiator, steps);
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

	// The member's open onboarding conversation, or a new one; one that asks again never closes on its own.
	private CompletableFuture<Conversation> conversation(long member, Fluctlight fluctlight, boolean deadline) {
		return conversations.find(member, ID)
				.map(CompletableFuture::completedFuture)
				.orElseGet(() -> conversations.open(ID, List.of(member), options(fluctlight, deadline)));
	}

	private void begin(long member, Conversation conversation, @Nullable Long initiator, Set<String> steps) {
		asked.ask(member, steps);
		OnboardingState state = new OnboardingState(member, conversation, initiator, steps);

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

	private ConversationOptions options(Fluctlight fluctlight, boolean deadline) {
		String name = texts.resolve(MESSAGES.conversation().name(fluctlight.getName()), fluctlight);
		String message = texts.resolve(MESSAGES.conversation().message(fluctlight.getAsMention()), fluctlight);

		return ConversationOptions.builder()
				.texts(new ConversationOptions.Texts(name, message, closingTexts))
				.close(close(deadline))
				.build();
	}

	// Closes once the member stopped answering for the deadline, with the reminders before; the journey closes it when it
	// ends. A verified member asked again is reminded but meets no deadline.
	private Conversations.Close close(boolean deadline) {
		OnboardingSettings.FollowUp followUp = settings.getObject().getFollowUp();
		Conversations.Close close = new Conversations.Close();
		close.setRemind(followUp.getReminders());
		if (deadline && followUp.getDeadline().isEnabled()) close.setIdle(followUp.getDeadline().getAfter());

		return close;
	}

	private Optional<JourneySession<OnboardingState>> session(long member) {
		return journeys.find(ID, member, ACTIVE, OnboardingState.class);
	}
}
