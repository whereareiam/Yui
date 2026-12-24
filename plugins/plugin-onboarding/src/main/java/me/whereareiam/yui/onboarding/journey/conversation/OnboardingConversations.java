package me.whereareiam.yui.onboarding.journey.conversation;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.conversation.Conversation;
import me.whereareiam.yui.api.conversation.ConversationService;
import me.whereareiam.yui.api.conversation.config.ConversationOptions;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.model.config.Conversations;
import me.whereareiam.yui.onboarding.journey.OnboardingJourneys;
import me.whereareiam.yui.onboarding.message.GeneratedJourneyMessages;
import me.whereareiam.yui.onboarding.message.JourneyMessages;
import me.whereareiam.yui.onboarding.model.OnboardingSettings;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.LongPredicate;

/**
 * The conversations onboardings happen in, of the purpose {@code onboarding}: they close with their journey, and on
 * their own as {@code follow-up} says, with its reminders, once the member stops answering.
 */
@Component
@RequiredArgsConstructor
public class OnboardingConversations {
	private static final JourneyMessages MESSAGES = new GeneratedJourneyMessages();

	private final ConversationService conversations;
	private final ObjectProvider<OnboardingSettings> settings;
	private final TextService texts;
	private final JourneyClosingTexts closingTexts;

	/**
	 * Takes up the conversations that were open when Yui stopped.
	 *
	 * @param asking whether a member, by their user id, is a verified one asked some steps again
	 * @return completes once they are taken up
	 */
	public @NotNull CompletableFuture<?> takeUp(@NotNull LongPredicate asking) {
		return conversations.resume(OnboardingJourneys.ID, stored -> ConversationOptions.builder()
				.close(close(stored.getPeople().keySet().stream().noneMatch(asking::test)))
				.texts(new ConversationOptions.Texts(null, null, closingTexts))
				.build());
	}

	/**
	 * @param fluctlight the member
	 * @param deadline   whether it closes on its own once the member stopped answering; one that asks again never does
	 * @return the member's open onboarding conversation, or a new one
	 */
	public @NotNull CompletableFuture<Conversation> open(@NotNull Fluctlight fluctlight, boolean deadline) {
		long member = fluctlight.getId();

		return conversations.find(member, OnboardingJourneys.ID)
				.map(CompletableFuture::completedFuture)
				.orElseGet(() -> conversations.open(OnboardingJourneys.ID, List.of(member), options(fluctlight, deadline)));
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
}
