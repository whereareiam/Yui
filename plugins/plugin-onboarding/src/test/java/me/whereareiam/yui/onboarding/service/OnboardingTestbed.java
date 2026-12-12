package me.whereareiam.yui.onboarding.service;

import lombok.Getter;
import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.conversation.InMemoryConversationService;
import me.whereareiam.yui.api.journey.InMemoryJourneyService;
import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.api.message.PlainEmbeds;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.model.config.settings.Settings;
import me.whereareiam.yui.api.service.HeldFactRoles;
import me.whereareiam.yui.api.service.InMemoryFluctlightService;
import me.whereareiam.yui.api.service.RecordingAuditService;
import me.whereareiam.yui.onboarding.journey.OnboardingJourneys;
import me.whereareiam.yui.onboarding.model.OnboardingSettings;
import me.whereareiam.yui.onboarding.repository.InMemoryAskedMemberRepository;
import me.whereareiam.yui.onboarding.repository.InMemoryVerifiedMemberRepository;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import net.dv8tion.jda.api.requests.restaction.CacheRestAction;
import org.springframework.beans.factory.ObjectProvider;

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

	private final InMemoryVerifiedMemberRepository members = new InMemoryVerifiedMemberRepository();
	private final HeldFactRoles roles = new HeldFactRoles();
	private final RecordingAuditService audit = new RecordingAuditService();
	private final InMemoryJourneyService journeyService = new InMemoryJourneyService();
	private final InMemoryConversationService conversations;
	private final OnboardingJourneys journeys;
	private final AskedMembers asked = new AskedMembers(new InMemoryAskedMemberRepository());
	private final User user = mock(User.class);
	private final DefaultOnboardingService service;

	/**
	 * @param onboarding Onboarding's settings
	 * @param channel    where every conversation is held
	 */
	public OnboardingTestbed(OnboardingSettings onboarding, MessageChannel channel) {
		VerifiedMembers verified = new VerifiedMembers(members, roles, provider(onboarding), event -> {}, MappedAtlas.empty());
		Settings settings = new Settings();
		settings.setGuild("1");

		JDA jda = jda();
		InMemoryFluctlightService fluctlights = new InMemoryFluctlightService(DiscordLocale.ENGLISH_US);
		fluctlights.put(Fluctlight.builder().user(user).primaryLanguage(DiscordLocale.ENGLISH_US).build());
		conversations = new InMemoryConversationService(channel);
		journeys = new OnboardingJourneys(journeyService, conversations, fluctlights, provider(onboarding), new KeyTextService());

		OnboardingAudit onboardingAudit = new OnboardingAudit(new KeyTextService(), new PlainEmbeds(), audit);
		service = new DefaultOnboardingService(verified, journeys, onboardingAudit, asked, provider(settings), provider(onboarding),
				new KeyTextService(), jda);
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
	private JDA jda() {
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
