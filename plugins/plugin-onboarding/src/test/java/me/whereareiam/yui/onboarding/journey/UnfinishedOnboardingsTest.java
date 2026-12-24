package me.whereareiam.yui.onboarding.journey;

import me.whereareiam.yui.api.event.conversation.ConversationClosedEvent;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.api.service.RecordingAuditService;
import me.whereareiam.yui.onboarding.journey.OnboardingJourneys;
import me.whereareiam.yui.onboarding.model.OnboardingSettings;
import me.whereareiam.yui.onboarding.service.OnboardingTestbed;
import me.whereareiam.yui.onboarding.type.DeadlineAction;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class UnfinishedOnboardingsTest {
	private static final long MEMBER = OnboardingTestbed.MEMBER;

	private OnboardingJourneys journeys;
	private RecordingAuditService audit;
	private UnfinishedOnboardings unfinished;

	@BeforeEach
	void setUp() {
		OnboardingSettings onboarding = OnboardingSettings.builder()
				.followUp(new OnboardingSettings.FollowUp(List.of(),
						new OnboardingSettings.Deadline(true, Duration.ofDays(1), DeadlineAction.NOTHING)))
				.build();
		OnboardingTestbed testbed = new OnboardingTestbed(onboarding, mock(MessageChannel.class));
		journeys = testbed.getJourneys();
		audit = testbed.getAudit();
		unfinished = testbed.getUnfinished();
	}

	@Test
	void aMemberPastTheDeadline_EndsTheOnboardingAndIsPosted() {
		journeys.start(MEMBER, null, Set.of()).join();
		audit.recorded().clear();

		assertTrue(unfinished.expire(MEMBER));

		assertFalse(journeys.isRunning(MEMBER));
		assertEquals(List.of("onboarding.timeout onboarding.audit.timeout.description <@42> none"), audit.recorded());
	}

	@Test
	void aConversationThatClosedWhenIdle_MeetsTheDeadline() {
		journeys.start(MEMBER, null, Set.of()).join();
		audit.recorded().clear();

		unfinished.closed(MEMBER, ConversationClosedEvent.Reason.IDLE);

		assertFalse(journeys.isRunning(MEMBER));
		assertEquals(List.of("onboarding.timeout onboarding.audit.timeout.description <@42> none"), audit.recorded());
	}

	@Test
	void aConversationClosedAnyOtherWay_EndsTheOnboardingWithoutTheDeadline() {
		journeys.start(MEMBER, null, Set.of()).join();
		audit.recorded().clear();

		unfinished.closed(MEMBER, ConversationClosedEvent.Reason.CHANNEL_GONE);

		assertFalse(journeys.isRunning(MEMBER));
		assertEquals(List.of(), audit.recorded());
	}

	@Test
	void aMemberWithoutAnOnboarding_DoesNotExpire() {
		assertFalse(unfinished.expire(MEMBER));
		assertEquals(List.of(), audit.recorded());
	}

	@Test
	void aMemberWhoLeftDuringOnboarding_IsPostedAsAbandoned() {
		journeys.start(MEMBER, null, Set.of()).join();

		unfinished.left(MEMBER);

		assertFalse(journeys.isRunning(MEMBER));
		assertEquals(List.of("onboarding.abandoned onboarding.audit.abandoned.description <@42> none"), audit.recorded());
	}
}
