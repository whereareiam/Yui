package me.whereareiam.yui.onboarding.service;

import me.whereareiam.yui.api.atlas.ref.RoleRef;
import me.whereareiam.yui.api.conversation.InMemoryConversationService;
import me.whereareiam.yui.api.event.conversation.ConversationClosedEvent;
import me.whereareiam.yui.api.event.journey.step.JourneyStepEnteredEvent;
import me.whereareiam.yui.api.journey.InMemoryJourneyService;
import me.whereareiam.yui.api.journey.session.model.JourneySession;
import me.whereareiam.yui.api.journey.session.model.JourneySessionRequest;
import me.whereareiam.yui.api.journey.type.JourneyStatus;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.api.service.RecordingAuditService;
import me.whereareiam.yui.onboarding.api.OnboardingService.Start;
import me.whereareiam.yui.onboarding.api.type.EarlierMembers;
import me.whereareiam.yui.onboarding.entity.VerifiedMemberEntity;
import me.whereareiam.yui.onboarding.journey.OnboardingJourneys;
import me.whereareiam.yui.onboarding.journey.OnboardingState;
import me.whereareiam.yui.onboarding.journey.step.WelcomeStep;
import me.whereareiam.yui.onboarding.model.OnboardingSettings;
import me.whereareiam.yui.onboarding.repository.VerifiedMemberRepository;
import me.whereareiam.yui.onboarding.type.DeadlineAction;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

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
	private InMemoryConversationService conversations;
	private OnboardingJourneys journeys;
	private RecordingAuditService audit;
	private User user;
	private AskedSteps askedSteps;
	private InMemoryJourneyService journeyService;
	private DefaultOnboardingService service;

	@BeforeEach
	void setUp() {
		OnboardingSettings onboarding = new OnboardingSettings(
				new OnboardingSettings.Triggers(),
				EarlierMembers.ASK_ONCE,
				new OnboardingSettings.FollowUp(List.of(),
						new OnboardingSettings.Deadline(true, Duration.ofDays(1), DeadlineAction.NOTHING)),
				VERIFIED_ROLE,
				new OnboardingSettings.Welcome()
		);
		OnboardingTestbed testbed = new OnboardingTestbed(onboarding, mock(MessageChannel.class));
		members = testbed.getMembers();
		conversations = testbed.getConversations();
		journeys = testbed.getJourneys();
		audit = testbed.getAudit();
		user = testbed.getUser();
		askedSteps = testbed.getAskedSteps();
		journeyService = testbed.getJourneyService();
		service = testbed.getService();
	}

	@Test
	void aMemberNotVerified_GetsAConversationAndTheStartIsPosted() {
		assertEquals(Start.STARTED, service.start(MEMBER, MODERATOR).join());
		assertTrue(journeys.isRunning(MEMBER));
		assertEquals(List.of("onboarding.started onboarding.audit.started.description <@42> <@7>"), audit.recorded());
	}

	@Test
	void aMemberPastTheDeadline_EndsTheOnboardingAndIsPosted() {
		journeys.start(MEMBER, null, Set.of()).join();
		audit.recorded().clear();

		assertTrue(service.expire(MEMBER));

		assertFalse(journeys.isRunning(MEMBER));
		assertEquals(List.of("onboarding.timeout onboarding.audit.timeout.description <@42> none"), audit.recorded());
	}

	@Test
	void aConversationThatClosedWhenIdle_MeetsTheDeadline() {
		journeys.start(MEMBER, null, Set.of()).join();
		audit.recorded().clear();

		service.closed(MEMBER, ConversationClosedEvent.Reason.IDLE);

		assertFalse(journeys.isRunning(MEMBER));
		assertEquals(List.of("onboarding.timeout onboarding.audit.timeout.description <@42> none"), audit.recorded());
	}

	@Test
	void aConversationClosedAnyOtherWay_EndsTheOnboardingWithoutTheDeadline() {
		journeys.start(MEMBER, null, Set.of()).join();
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
	void aVerifiedMember_IsLeftAlone() {
		members.save(new VerifiedMemberEntity(MEMBER, Instant.EPOCH));

		assertEquals(Start.VERIFIED, service.start(MEMBER, null).join());
		assertFalse(journeys.isRunning(MEMBER));
		assertEquals(List.of(), audit.recorded());
	}

	@Test
	void aMemberInOnboarding_IsLeftAlone() {
		journeys.start(MEMBER, null, Set.of()).join();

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
		journeys.start(MEMBER, null, Set.of()).join();

		service.left(MEMBER);

		assertFalse(journeys.isRunning(MEMBER));
		assertEquals(List.of("onboarding.abandoned onboarding.audit.abandoned.description <@42> none"), audit.recorded());
	}

	@Test
	void aVerifiedMemberAsked_TakesOnlyTheAskedStepsAndStaysUnposted() {
		members.save(new VerifiedMemberEntity(MEMBER, Instant.EPOCH));

		assertEquals(Start.STARTED, service.ask(MEMBER, Set.of("interests")).join());

		OnboardingState state = journeyService
				.find(OnboardingJourneys.ID, MEMBER, EnumSet.allOf(JourneyStatus.class), OnboardingState.class)
				.orElseThrow()
				.getState();
		assertEquals(Set.of("interests"), state.getAsked());
		assertEquals(Set.of("interests"), askedSteps.running(MEMBER));
		assertEquals(List.of(), audit.recorded());
	}

	@Test
	void aMemberNotVerifiedAsked_OnboardsInFull() {
		assertEquals(Start.STARTED, service.ask(MEMBER, Set.of("interests")).join());

		assertEquals(Set.of(), askedSteps.running(MEMBER));
		assertEquals(1, audit.recorded().size());
	}

	@Test
	void aStepAskedAgain_StaysAskedOnceTheOnboardingEnds() {
		askedSteps.ask(MEMBER, Set.of("interests"));

		askedSteps.ended(MEMBER);

		assertEquals(Set.of(), askedSteps.running(MEMBER));
		assertTrue(askedSteps.wasAsked(MEMBER, "interests"));
	}

	@Test
	void aMemberEnteringAStep_CountsAsAskedIt() {
		JourneySessionRequest<Object> request = JourneySessionRequest
				.builder(OnboardingJourneys.ID, MEMBER, Object.class, new Object())
				.build();
		JourneySession<Object> session = JourneySession.start("s1", request, "in-memory").entering(WelcomeStep.ID);

		journeys.onEntered(new JourneyStepEnteredEvent(session, WelcomeStep.ID));

		assertTrue(askedSteps.wasAsked(MEMBER, WelcomeStep.ID));
		assertFalse(askedSteps.wasAsked(MEMBER, "languages"));
	}
}
