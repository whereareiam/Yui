package me.whereareiam.yui.onboarding.service;

import me.whereareiam.yui.api.fact.RecordingFacts;
import me.whereareiam.yui.api.fact.RecordingFacts.Changed;
import me.whereareiam.yui.onboarding.api.MemberVerifiedEvent;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The fact that a member is verified: kept and announced to Yui.
 */
class VerifiedMembersTest {
	private static final long MEMBER = 42L;

	private final List<Object> published = new ArrayList<>();
	private final RecordingFacts facts = new RecordingFacts();
	private final VerifiedMembers verified = new VerifiedMembers(new OnboardingTestbed.Members(), facts, published::add, Clock.systemUTC());

	@Test
	void verify_AnnouncesTheFactAndTheVerification() {
		verified.verify(MEMBER);

		assertTrue(verified.isVerified(MEMBER));
		assertEquals(List.of(new Changed(MEMBER, VerifiedMembers.FACT)), facts.changes());
		assertEquals(MEMBER, assertInstanceOf(MemberVerifiedEvent.class, published.getFirst()).getMember());
	}

	@Test
	void forget_DropsTheFactWithoutAnnouncingIt() {
		verified.verify(MEMBER);

		verified.forget(MEMBER);

		assertFalse(verified.isVerified(MEMBER));
		assertEquals(List.of(new Changed(MEMBER, VerifiedMembers.FACT)), facts.changes());
	}
}
