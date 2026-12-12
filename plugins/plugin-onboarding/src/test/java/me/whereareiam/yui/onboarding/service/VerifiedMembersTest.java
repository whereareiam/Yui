package me.whereareiam.yui.onboarding.service;

import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.event.FactChangedEvent;
import me.whereareiam.yui.api.service.HeldFactRoles;
import me.whereareiam.yui.onboarding.api.MemberVerifiedEvent;
import me.whereareiam.yui.onboarding.model.OnboardingSettings;
import me.whereareiam.yui.onboarding.repository.InMemoryVerifiedMemberRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The fact that a member is verified: kept, followed by a role, and announced for whatever depends on members' facts.
 */
class VerifiedMembersTest {
	private static final long MEMBER = 42L;

	private final List<Object> published = new ArrayList<>();
	private VerifiedMembers verified;

	@BeforeEach
	void setUp() {
		verified = new VerifiedMembers(new InMemoryVerifiedMemberRepository(), new HeldFactRoles(),
				OnboardingTestbed.provider(new OnboardingSettings()), published::add, MappedAtlas.empty());
	}

	@Test
	void verify_AnnouncesTheChangedFactBeforeTheVerification() {
		verified.verify(MEMBER);

		assertTrue(verified.isVerified(MEMBER));
		assertEquals(2, published.size());
		assertEquals(new FactChangedEvent(MEMBER, "onboarding:verified"), published.getFirst());
		assertEquals(MEMBER, assertInstanceOf(MemberVerifiedEvent.class, published.getLast()).getMember());
	}

	@Test
	void forget_AnnouncesTheChangedFact() {
		verified.verify(MEMBER);
		published.clear();

		verified.forget(MEMBER);

		assertFalse(verified.isVerified(MEMBER));
		assertEquals(List.of(new FactChangedEvent(MEMBER, "onboarding:verified")), published);
	}
}
