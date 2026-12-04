package me.whereareiam.yui.onboarding.service;

import me.whereareiam.yui.api.conversation.InMemoryConversationService;
import me.whereareiam.yui.api.journey.InMemoryJourneyService;
import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.api.message.PlainEmbeds;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.model.config.settings.Settings;
import me.whereareiam.yui.api.service.HeldFactRoles;
import me.whereareiam.yui.api.service.HeldFactRoles.Hold;
import me.whereareiam.yui.api.service.InMemoryFluctlightService;
import me.whereareiam.yui.api.service.RecordingAuditService;
import me.whereareiam.yui.onboarding.api.OnboardingService.Start;
import me.whereareiam.yui.onboarding.entity.VerifiedMemberEntity;
import me.whereareiam.yui.onboarding.journey.OnboardingJourneys;
import me.whereareiam.yui.onboarding.model.OnboardingSettings;
import me.whereareiam.yui.onboarding.repository.InMemoryVerifiedMemberRepository;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import net.dv8tion.jda.api.requests.restaction.CacheRestAction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DefaultOnboardingServiceTest {
	private static final long MEMBER = 42L;
	private static final long MODERATOR = 7L;
	private static final String VERIFIED_ROLE = "9";

	private InMemoryVerifiedMemberRepository members;
	private HeldFactRoles roles;
	private InMemoryConversationService conversations;
	private OnboardingJourneys journeys;
	private RecordingAuditService audit;
	private User user;
	private DefaultOnboardingService service;

	@BeforeEach
	void setUp() {
		members = new InMemoryVerifiedMemberRepository();
		roles = new HeldFactRoles();
		audit = new RecordingAuditService();
		OnboardingSettings onboarding = new OnboardingSettings(
				new OnboardingSettings.Triggers(),
				new OnboardingSettings.Deadline(),
				VERIFIED_ROLE
		);
		VerifiedMembers verified = new VerifiedMembers(members, roles, provider(onboarding), event -> {});

		Settings settings = new Settings();
		settings.setGuild("1");

		JDA jda = jda();
		InMemoryFluctlightService fluctlights = new InMemoryFluctlightService(DiscordLocale.ENGLISH_US);
		fluctlights.put(Fluctlight.builder().user(user).primaryLanguage(DiscordLocale.ENGLISH_US).build());
		conversations = new InMemoryConversationService(mock(MessageChannel.class));
		journeys = new OnboardingJourneys(
				new InMemoryJourneyService(),
				conversations,
				fluctlights,
				provider(onboarding),
				new KeyTextService()
		);

		OnboardingAudit onboardingAudit = new OnboardingAudit(new KeyTextService(), new PlainEmbeds(), audit);

		service = new DefaultOnboardingService(verified, journeys, onboardingAudit, provider(settings), jda);
	}

	@Test
	void aMemberNotVerified_GetsAConversationAndTheStartIsPosted() {
		assertEquals(Start.STARTED, service.start(MEMBER, MODERATOR).join());
		assertTrue(journeys.isRunning(MEMBER));
		assertEquals(List.of("onboarding.started onboarding.audit.started.description <@42> <@7>"), audit.recorded());
	}

	@Test
	void aVerifiedMember_HoldsTheRoleAgainInstead() {
		members.save(new VerifiedMemberEntity(MEMBER, Instant.EPOCH));

		assertEquals(Start.VERIFIED, service.start(MEMBER, null).join());
		assertEquals(List.of(new Hold(MEMBER, "9", true, "verified")), roles.holds());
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

	@SuppressWarnings("unchecked")
	private static <T> ObjectProvider<T> provider(T value) {
		ObjectProvider<T> provider = mock(ObjectProvider.class);
		when(provider.getObject()).thenReturn(value);

		return provider;
	}

	@SuppressWarnings("unchecked")
	private JDA jda() {
		user = mock(User.class);
		when(user.getIdLong()).thenReturn(MEMBER);
		when(user.getName()).thenReturn("member");
		when(user.getAsMention()).thenReturn("<@" + MEMBER + ">");
		Member member = mock(Member.class);
		when(member.getIdLong()).thenReturn(MEMBER);
		when(member.getUser()).thenReturn(user);

		CacheRestAction<Member> retrieval = mock(CacheRestAction.class);
		when(retrieval.submit()).thenReturn(CompletableFuture.completedFuture(member));
		Guild guild = mock(Guild.class);
		when(guild.retrieveMemberById(MEMBER)).thenReturn(retrieval);
		JDA jda = mock(JDA.class);
		when(jda.getGuildById("1")).thenReturn(guild);

		return jda;
	}
}
