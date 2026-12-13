package me.whereareiam.yui.onboarding.service;

import lombok.Getter;
import me.whereareiam.yui.api.conversation.InMemoryConversationService;
import me.whereareiam.yui.api.fact.RecordingFacts;
import me.whereareiam.yui.api.journey.InMemoryJourneyService;
import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.api.message.PlainEmbeds;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.persistence.InMemoryRepository;
import me.whereareiam.yui.api.service.FixedHomeGuild;
import me.whereareiam.yui.api.service.HomeGuild;
import me.whereareiam.yui.api.service.InMemoryFluctlightService;
import me.whereareiam.yui.api.service.RecordingAuditService;
import me.whereareiam.yui.onboarding.entity.AskedStepEntity;
import me.whereareiam.yui.onboarding.entity.VerifiedMemberEntity;
import me.whereareiam.yui.onboarding.journey.JourneyClosingTexts;
import me.whereareiam.yui.onboarding.journey.OnboardingJourneys;
import me.whereareiam.yui.onboarding.model.OnboardingSettings;
import me.whereareiam.yui.onboarding.repository.AskedStepRepository;
import me.whereareiam.yui.onboarding.repository.VerifiedMemberRepository;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import net.dv8tion.jda.api.requests.restaction.CacheRestAction;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Clock;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Onboarding's services without Yui and without Discord, for the tests of what uses them: one member of guild
 * {@code 1}, held in memory, whose conversations all happen in one channel.
 */
@Getter
public final class OnboardingTestbed {
	/**
	 * The member onboarding is for.
	 */
	public static final long MEMBER = 42L;

	private final VerifiedMemberRepository members = new Members();
	private final RecordingFacts facts = new RecordingFacts();
	private final RecordingAuditService audit = new RecordingAuditService();
	private final InMemoryJourneyService journeyService = new InMemoryJourneyService();
	private final InMemoryConversationService conversations;
	private final OnboardingJourneys journeys;
	private final AskedSteps askedSteps = new AskedSteps(new Asked(), Clock.systemUTC());
	private final User user = mock(User.class);
	private final Guild guild = mock(Guild.class);
	private final InMemoryFluctlightService fluctlights = new InMemoryFluctlightService(DiscordLocale.ENGLISH_US);
	private final VerifiedMembers verified;
	private final DefaultOnboardingService service;

	/**
	 * @param onboarding Onboarding's settings
	 * @param channel    where every conversation is held
	 */
	public OnboardingTestbed(OnboardingSettings onboarding, MessageChannel channel) {
		this(onboarding, channel, event -> {
		});
	}

	/**
	 * @param onboarding Onboarding's settings
	 * @param channel    where every conversation is held
	 * @param events     where the verification of a member is published
	 */
	public OnboardingTestbed(OnboardingSettings onboarding, MessageChannel channel, ApplicationEventPublisher events) {
		verified = new VerifiedMembers(members, facts, provider(onboarding), events, Clock.systemUTC());
		HomeGuild home = home();
		fluctlights.put(Fluctlight.builder().user(user).primaryLanguage(DiscordLocale.ENGLISH_US).build());
		conversations = new InMemoryConversationService(channel);
		journeys = new OnboardingJourneys(journeyService, conversations, fluctlights, provider(onboarding), new KeyTextService(),
				new JourneyClosingTexts(new KeyTextService()), askedSteps);

		OnboardingAudit onboardingAudit = new OnboardingAudit(new KeyTextService(), new PlainEmbeds(), audit);
		service = new DefaultOnboardingService(verified, journeys, onboardingAudit, askedSteps, provider(onboarding),
				new KeyTextService(), home);
	}

	/**
	 * @return a provider that always gives the value
	 */
	@SuppressWarnings("unchecked")
	public static <T> ObjectProvider<T> provider(T value) {
		ObjectProvider<T> provider = mock(ObjectProvider.class);
		when(provider.getObject()).thenReturn(value);

		return provider;
	}

	@SuppressWarnings("unchecked")
	private HomeGuild home() {
		when(user.getIdLong()).thenReturn(MEMBER);
		when(user.getName()).thenReturn("member");
		when(user.getAsMention()).thenReturn("<@" + MEMBER + ">");
		Member member = mock(Member.class);
		when(member.getIdLong()).thenReturn(MEMBER);
		when(member.getUser()).thenReturn(user);

		CacheRestAction<Member> retrieval = mock(CacheRestAction.class);
		when(retrieval.submit()).thenReturn(CompletableFuture.completedFuture(member));
		when(guild.retrieveMemberById(MEMBER)).thenReturn(retrieval);

		return new FixedHomeGuild(guild);
	}

	/**
	 * {@code onboarding_members} in memory.
	 */
	static final class Members extends InMemoryRepository<VerifiedMemberEntity, Long> implements VerifiedMemberRepository {
		Members() {
			super(VerifiedMemberEntity::getUserId);
		}
	}

	/**
	 * {@code onboarding_asked_steps} in memory.
	 */
	static final class Asked extends InMemoryRepository<AskedStepEntity, AskedStepEntity.Key> implements AskedStepRepository {
		Asked() {
			super(step -> new AskedStepEntity.Key(step.getUserId(), step.getStep()));
		}

		@Override
		public List<AskedStepEntity> findByUserId(Long userId) {
			return findAll(step -> step.getUserId().equals(userId));
		}
	}
}
