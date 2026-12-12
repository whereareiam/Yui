package me.whereareiam.yui.onboarding.journey;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.conversation.ConversationService;
import me.whereareiam.yui.api.event.journey.JourneyCancelledEvent;
import me.whereareiam.yui.api.event.journey.JourneyCompletedEvent;
import me.whereareiam.yui.api.event.journey.JourneyEvent;
import me.whereareiam.yui.api.event.journey.JourneyFailedEvent;
import me.whereareiam.yui.onboarding.service.AskedSteps;
import me.whereareiam.yui.onboarding.service.OnboardingAudit;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * What follows the end of onboarding: its conversation closes, the steps a verified member was asked again no longer
 * run, and the audit trail hears how a full onboarding ended. A member who
 * left is posted as abandoned where that happened, and one past the deadline when their conversation closed on its
 * own ({@code DefaultOnboardingService#expire}).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JourneyOutcomes {
	private final ConversationService conversations;
	private final OnboardingAudit audit;
	private final AskedSteps asked;

	@EventListener
	public void onCompleted(JourneyCompletedEvent event) {
		OnboardingState state = state(event);
		if (state == null) return;

		conversations.close(state.getConversation());
		asked.ended(state.getMember());
		if (state.isAsking()) {
			log.info("[Onboarding] {} answered the steps {} again", state.getMember(), state.getAsked());
			return;
		}

		log.info("[Onboarding] {} finished onboarding", state.getMember());
		audit.post(OnboardingAudit.Entry.COMPLETED, state.getMember());
	}

	@EventListener
	public void onCancelled(JourneyCancelledEvent event) {
		OnboardingState state = state(event);
		if (state == null) return;

		conversations.close(state.getConversation());
		asked.ended(state.getMember());
	}

	@EventListener
	public void onFailed(JourneyFailedEvent event) {
		OnboardingState state = state(event);
		if (state == null) return;

		log.warn("[Onboarding] The onboarding of {} failed", state.getMember());
		conversations.close(state.getConversation());
		asked.ended(state.getMember());
		if (!state.isAsking()) audit.post(OnboardingAudit.Entry.FAILED, state.getMember());
	}

	private static OnboardingState state(JourneyEvent event) {
		if (!OnboardingJourneys.ID.equals(event.getSession().getJourneyId())) return null;

		return event.getSession().getState(OnboardingState.class);
	}
}
