package me.whereareiam.yui.onboarding.service;

import me.whereareiam.yui.api.atlas.ref.RoleRef;
import me.whereareiam.yui.api.fact.FactRole;
import me.whereareiam.yui.api.fact.RecordingFacts;
import me.whereareiam.yui.api.fact.RecordingFacts.Changed;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.onboarding.api.MemberVerifiedEvent;
import me.whereareiam.yui.onboarding.api.type.EarlierMembers;
import me.whereareiam.yui.onboarding.model.OnboardingSettings;
import me.whereareiam.yui.onboarding.type.DeadlineAction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The fact that a member is verified: kept, announced to Yui, and answered as the verified role.
 */
class VerifiedMembersTest {
	private static final long MEMBER = 42L;
	private static final RoleRef VERIFIED_ROLE = RoleRef.of("9");

	private final List<Object> published = new ArrayList<>();
	private final RecordingFacts facts = new RecordingFacts();
	private VerifiedMembers verified;

	@BeforeEach
	void setUp() {
		OnboardingSettings settings = new OnboardingSettings(
				new OnboardingSettings.Triggers(),
				EarlierMembers.ASK_ONCE,
				new OnboardingSettings.FollowUp(List.of(),
						new OnboardingSettings.Deadline(true, Duration.ofDays(1), DeadlineAction.NOTHING)),
				VERIFIED_ROLE,
				new OnboardingSettings.Welcome()
		);
		verified = new VerifiedMembers(new OnboardingTestbed.Members(), facts, OnboardingTestbed.provider(settings), published::add,
				Clock.systemUTC());
	}

	@Test
	void verify_AnnouncesTheFactAndTheVerification() {
		verified.verify(MEMBER);

		assertTrue(verified.isVerified(MEMBER));
		assertEquals(List.of(new Changed(MEMBER, VerifiedMembers.FACT)), facts.changes());
		assertEquals(MEMBER, assertInstanceOf(MemberVerifiedEvent.class, published.getFirst()).getMember());
	}

	@Test
	void roles_HoldTheVerifiedRoleExactlyWhenVerified() {
		assertEquals(List.of(new FactRole(VERIFIED_ROLE, false, null)), verified.roles(MEMBER));

		verified.verify(MEMBER);

		assertEquals(List.of(new FactRole(VERIFIED_ROLE, true, null)), verified.roles(MEMBER));
	}

	@Test
	void forget_DropsTheFactWithoutAnnouncingIt() {
		verified.verify(MEMBER);

		verified.forget(MEMBER);

		assertFalse(verified.isVerified(MEMBER));
		assertEquals(List.of(new Changed(MEMBER, VerifiedMembers.FACT)), facts.changes());
	}
}
