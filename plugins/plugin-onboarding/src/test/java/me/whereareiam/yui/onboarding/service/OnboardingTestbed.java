package me.whereareiam.yui.onboarding.service;

import com.fasterxml.jackson.core.type.TypeReference;
import lombok.Getter;
import me.whereareiam.conditia.Conditions;
import me.whereareiam.configura.Configura;
import me.whereareiam.yui.api.atlas.MappedAtlas;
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
import me.whereareiam.yui.api.type.ConfigurationType;
import me.whereareiam.yui.common.configuration.ConfiguraConfiguration;
import me.whereareiam.yui.common.permission.DefaultRequirementChecks;
import me.whereareiam.yui.common.permission.PermissionConfiguration;
import me.whereareiam.yui.common.permission.member.LanguageCondition;
import me.whereareiam.yui.onboarding.entity.AskedStepEntity;
import me.whereareiam.yui.onboarding.entity.VerifiedMemberEntity;
import me.whereareiam.yui.onboarding.journey.OfferedSteps;
import me.whereareiam.yui.onboarding.journey.OnboardingJourneys;
import me.whereareiam.yui.onboarding.journey.UnfinishedOnboardings;
import me.whereareiam.yui.onboarding.journey.conversation.JourneyClosingTexts;
import me.whereareiam.yui.onboarding.journey.conversation.OnboardingConversations;
import me.whereareiam.yui.onboarding.journey.step.ListedSteps;
import me.whereareiam.yui.onboarding.model.OnboardingSettings;
import me.whereareiam.yui.onboarding.model.StepGroup;
import me.whereareiam.yui.onboarding.model.StepGroups;
import me.whereareiam.yui.onboarding.repository.AskedStepRepository;
import me.whereareiam.yui.onboarding.repository.VerifiedMemberRepository;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import net.dv8tion.jda.api.requests.restaction.CacheRestAction;
import net.dv8tion.jda.api.utils.concurrent.Task;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Clock;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

import static org.mockito.ArgumentMatchers.any;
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

	/**
	 * Reads what is written in a file the way Yui does.
	 */
	public static final Configura CONFIGURA = ConfiguraConfiguration.build(ConfigurationType.YAML, MappedAtlas::empty);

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
	private final Conditions conditions;
	private final ListedSteps listed;
	private final OfferedSteps offered;
	private final DefaultOnboardingService service;
	private final UnfinishedOnboardings unfinished;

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
		verified = new VerifiedMembers(members, facts, events, Clock.systemUTC());
		HomeGuild home = home();
		fluctlights.put(Fluctlight.builder().user(user).primaryLanguage(DiscordLocale.ENGLISH_US).build());
		conversations = new InMemoryConversationService(channel);
		conditions = new PermissionConfiguration().conditions(CONFIGURA, Clock.systemUTC(), List.of(new LanguageCondition()));
		listed = new ListedSteps(conditions, new DefaultRequirementChecks(home, fluctlights), provider(onboarding));
		listed.bind();
		journeys = new OnboardingJourneys(journeyService, new OnboardingConversations(conversations, provider(onboarding),
				new KeyTextService(), new JourneyClosingTexts(new KeyTextService())), fluctlights, askedSteps, listed);
		offered = new OfferedSteps(home, verified, askedSteps, listed, journeys);

		OnboardingAudit onboardingAudit = new OnboardingAudit(new KeyTextService(), new PlainEmbeds(), audit);
		service = new DefaultOnboardingService(verified, journeys, onboardingAudit, askedSteps, listed, offered,
				new KeyTextService(), home);
		unfinished = new UnfinishedOnboardings(journeys, onboardingAudit, provider(onboarding), new KeyTextService(), home);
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

	/**
	 * @param yaml the {@code steps} of Onboarding's settings
	 * @return the settings with them
	 */
	public static OnboardingSettings listing(String yaml) {
		try {
			List<StepGroup> steps = CONFIGURA.mapper().readValue(yaml, new TypeReference<>() {
			});
			return OnboardingSettings.builder().steps(new StepGroups(steps)).build();
		} catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}
	}

	@SuppressWarnings("unchecked")
	private HomeGuild home() {
		when(user.getIdLong()).thenReturn(MEMBER);
		when(user.getName()).thenReturn("member");
		when(user.getAsMention()).thenReturn("<@" + MEMBER + ">");
		Member member = mock(Member.class);
		when(member.getIdLong()).thenReturn(MEMBER);
		when(member.getUser()).thenReturn(user);
		when(member.getGuild()).thenReturn(guild);
		when(guild.getMemberById(MEMBER)).thenReturn(member);
		when(guild.getMember(user)).thenReturn(member);
		Task<List<Member>> loading = mock(Task.class);
		when(guild.loadMembers()).thenReturn(loading);
		when(loading.onSuccess(any())).thenAnswer(call -> {
			call.<Consumer<List<Member>>>getArgument(0).accept(List.of(member));
			return loading;
		});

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
