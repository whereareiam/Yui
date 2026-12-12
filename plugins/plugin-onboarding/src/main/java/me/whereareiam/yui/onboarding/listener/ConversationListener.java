package me.whereareiam.yui.onboarding.listener;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.conversation.Conversation;
import me.whereareiam.yui.api.conversation.ConversationPart;
import me.whereareiam.yui.api.event.conversation.ConversationClosedEvent;
import me.whereareiam.yui.onboarding.journey.OnboardingJourneys;
import me.whereareiam.yui.onboarding.service.DefaultOnboardingService;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * An onboarding conversation that closes before its journey ended ends the journey: past the deadline, the member
 * meets it; deleted by hand or left, it just ends.
 */
@Component
@RequiredArgsConstructor
public class ConversationListener {
	private final DefaultOnboardingService onboarding;

	@EventListener
	public void onClosed(@NotNull ConversationClosedEvent event) {
		Conversation conversation = event.getConversation();
		if (!OnboardingJourneys.ID.equals(conversation.getPurpose())) return;

		conversation.people(ConversationPart.MEMBER).forEach(member -> onboarding.closed(member, event.getReason()));
	}
}
