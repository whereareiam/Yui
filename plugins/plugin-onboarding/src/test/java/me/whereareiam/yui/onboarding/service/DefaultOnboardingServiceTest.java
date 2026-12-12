package me.whereareiam.yui.onboarding.service;

import me.whereareiam.yui.api.atlas.ref.RoleRef;
import me.whereareiam.yui.api.conversation.InMemoryConversationService;
import me.whereareiam.yui.api.event.conversation.ConversationClosedEvent;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.api.service.HeldFactRoles;
import me.whereareiam.yui.api.service.HeldFactRoles.Held;
import me.whereareiam.yui.api.service.RecordingAuditService;
import me.whereareiam.yui.onboarding.api.OnboardingService.Start;
import me.whereareiam.yui.onboarding.entity.VerifiedMemberEntity;
import me.whereareiam.yui.onboarding.journey.OnboardingJourneys;
import me.whereareiam.yui.onboarding.model.OnboardingSettings;
import me.whereareiam.yui.onboarding.repository.VerifiedMemberRepository;
import me.whereareiam.yui.onboarding.type.DeadlineAction;
import me.whereareiam.yui.onboarding.type.EarlierMembers;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DefaultOnboardingServiceTest {
	private static final long MEMBER = OnboardingTestbed.MEMBER;
	private static final long MODERATOR = 7L;
	private static final RoleRef VERIFIED_ROLE = RoleRef.of("9");

	private VerifiedMemberRepository members;
	private HeldFactRoles roles;
	private InMemoryConversationService conversations;
	private OnboardingJourneys journeys;
	private RecordingAuditService audit;
	private User user;
	private AskedMembers asked;
	private DefaultOnboardingService service;

	@BeforeEach
	void setUp() {
		OnboardingSettings onboarding = new OnboardingSettings(
				new OnboardingSettings.Triggers(),
				EarlierMembers.ASK_ONCE,
				new OnboardingSettings.FollowUp(List.of(),
						new OnboardingSettings.Deadline(true, Duration.ofDays(1), DeadlineAction.NOTHING)),
				VERIFIED_ROLE
		);
		OnboardingTestbed testbed = new OnboardingTestbed(onboarding, mock(MessageChannel.class));
		members = testbed.getMembers();
		roles = testbed.getRoles();
		conversations = testbed.getConversations();
		journeys = testbed.getJourneys();
		audit = testbed.getAudit();
		user = testbed.getUser();
		asked = testbed.getAsked();
		service = testbed.getService();
	}

	@Test
	void aMemberNotVerified_GetsAConversationAndTheStartIsPosted() {
		assertEquals(Start.STARTED, service.start(MEMBER, MODERATOR).join());
		assertTrue(journeys.isRunning(MEMBER));
		assertEquals(List.of("onboarding.started onboarding.audit.started.description <@42> <@7>"), audit.recorded());
	}

	@Test
	void aMemberOnboardingStartedFor_IsRecordedAsAsked() {
		service.start(MEMBER, null).join();

		assertTrue(asked.wasAsked(MEMBER));
	}

	@Test
	void aMemberPastTheDeadline_EndsTheOnboardingAndIsPosted() {
		journeys.start(MEMBER, null).join();
		audit.recorded().clear();

		assertTrue(service.expire(MEMBER));

		assertFalse(journeys.isRunning(MEMBER));
		assertEquals(List.of("onboarding.timeout onboarding.audit.timeout.description <@42> none"), audit.recorded());
	}

	@Test
	void aConversationThatClosedWhenIdle_MeetsTheDeadline() {
		journeys.start(MEMBER, null).join();
		audit.recorded().clear();

		service.closed(MEMBER, ConversationClosedEvent.Reason.IDLE);

		assertFalse(journeys.isRunning(MEMBER));
		assertEquals(List.of("onboarding.timeout onboarding.audit.timeout.description <@42> none"), audit.recorded());
	}

	@Test
	void aConversationClosedAnyOtherWay_EndsTheOnboardingWithoutTheDeadline() {
		journeys.start(MEMBER, null).join();
		audit.recorded().clear();

		service.closed(MEMBER, ConversationClosedEvent.Reason.CHANNEL_GONE);

		assertFalse(journeys.isRunning(MEMBER));
		assertEquals(List.of(), audit.recorded());
	}

	@Test
	void aMemberWithoutAnOnboarding_DoesNotExpire() {
		assertFalse(service.expire(MEMBER));
		assertEquals(List.of(), audit.recorded());
	}

	@Test
	void aVerifiedMember_HoldsTheRoleAgainInstead() {
		members.save(new VerifiedMemberEntity(MEMBER, Instant.EPOCH));

		assertEquals(Start.VERIFIED, service.start(MEMBER, null).join());
		assertEquals(List.of(new Held(MEMBER, "9", true, "verified")), roles.holds());
		assertFalse(journeys.isRunning(MEMBER));
	}

	@Test
	void aMemberInOnboarding_IsLeftAlone() {
		journeys.start(MEMBER, null).join();

		assertEquals(Start.RUNNING, service.start(MEMBER, null).join());
		assertEquals(List.of(), audit.recorded());
	}

	@Test
	void aBot_IsNeverVerified() {
		when(user.isBot()).thenReturn(true);

		assertEquals(Start.REFUSED, service.start(MEMBER, null).join());
		assertFalse(journeys.isRunning(MEMBER));
	}

	@Test
	void noConversation_RefusesWithoutAnAuditEntry() {
		conversations.refuseOpening();

		assertEquals(Start.REFUSED, service.start(MEMBER, null).join());
		assertEquals(List.of(), audit.recorded());
	}

	@Test
	void aMemberWhoLeftDuringOnboarding_IsPostedAsAbandoned() {
		journeys.start(MEMBER, null).join();

		service.left(MEMBER);

		assertFalse(journeys.isRunning(MEMBER));
		assertEquals(List.of("onboarding.abandoned onboarding.audit.abandoned.description <@42> none"), audit.recorded());
	}
}
