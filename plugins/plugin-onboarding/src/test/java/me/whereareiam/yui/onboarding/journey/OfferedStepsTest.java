package me.whereareiam.yui.onboarding.journey;

import me.whereareiam.yui.api.event.journey.JourneyStepsChangedEvent;
import me.whereareiam.yui.onboarding.entity.VerifiedMemberEntity;
import me.whereareiam.yui.onboarding.service.OnboardingTestbed;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Set;

import static me.whereareiam.yui.onboarding.service.OnboardingTestbed.MEMBER;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.mock;

class OfferedStepsTest {
	private static final JourneyStepsChangedEvent ATTACHED =
			new JourneyStepsChangedEvent(OnboardingJourneys.ID, Set.of("interests", "links"));
	private OnboardingTestbed testbed;
	private OfferedSteps offered;

	@BeforeEach
	void setUp() {
		testbed = new OnboardingTestbed(OnboardingTestbed.listing("""
				- { group: profile, earlier-members: ask-once, steps: [interests, links] }
				- { group: german, earlier-members: ask-once, when: [ { language: de } ], steps: [stammtisch] }
				- { group: quiet, steps: [badges] }
				"""), mock(MessageChannel.class));
		offered = testbed.getOffered();
		testbed.getMembers().save(new VerifiedMemberEntity(MEMBER, Instant.EPOCH));
	}

	@Test
	void whatIsOfferedAsYuiStarts_IsAskedTogetherOnceEveryPluginIsAttached() {
		offered.offer("interests", member -> true);
		offered.offer("links", member -> true);
		assertFalse(testbed.getJourneys().isRunning(MEMBER));

		offered.onSteps(ATTACHED);

		assertEquals(Set.of("interests", "links"), testbed.getAskedSteps().running(MEMBER));
	}

	@Test
	void whatIsOfferedLater_IsAskedAtOnce() {
		offered.onSteps(ATTACHED);

		offered.offer("links", member -> true);

		assertEquals(Set.of("links"), testbed.getAskedSteps().running(MEMBER));
	}

	@Test
	void aMember_IsNotAskedWhatTheySaw_HaveNothingToAnswerIn_OrIsNotForThem() {
		testbed.getAskedSteps().entered(MEMBER, "interests");
		offered.onSteps(ATTACHED);

		offered.offer("interests", member -> true);
		offered.offer("links", member -> false);
		offered.offer("stammtisch", member -> true);
		offered.offer("badges", member -> true);

		assertFalse(testbed.getJourneys().isRunning(MEMBER));
	}

	@Test
	void aMemberWhoIsNotVerified_IsNotAsked() {
		testbed.getMembers().deleteById(MEMBER);
		offered.onSteps(ATTACHED);

		offered.offer("interests", member -> true);

		assertFalse(testbed.getJourneys().isRunning(MEMBER));
	}
}
