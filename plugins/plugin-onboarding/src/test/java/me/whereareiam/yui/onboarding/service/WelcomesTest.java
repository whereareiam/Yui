package me.whereareiam.yui.onboarding.service;

import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.atlas.ref.ChannelRef;
import me.whereareiam.yui.api.language.NativeLanguageNames;
import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.api.message.PlainEmbeds;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.service.FixedHomeGuild;
import me.whereareiam.yui.api.type.DiscordKind;
import me.whereareiam.yui.onboarding.api.MemberVerifiedEvent;
import me.whereareiam.yui.onboarding.model.OnboardingSettings;
import net.dv8tion.jda.api.entities.Message.MentionType;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.channel.middleman.GuildMessageChannel;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import net.dv8tion.jda.api.requests.restaction.MessageCreateAction;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import static me.whereareiam.yui.onboarding.service.OnboardingTestbed.MEMBER;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * A member who finished onboarding is welcomed in the chat of their primary language, else in the fallback channel,
 * once, and only when {@code welcome} names a channel.
 */
class WelcomesTest {
	private static final long CHAT = 100L;
	private static final long CHAT_DE = 101L;
	private static final Instant NOW = Instant.parse("2026-12-13T12:00:00Z");

	private final MappedAtlas atlas = MappedAtlas.empty()
			.with("chat", DiscordKind.CHANNEL, CHAT)
			.with("chat-de", DiscordKind.CHANNEL, CHAT_DE);
	private final GuildMessageChannel chat = channel();
	private final GuildMessageChannel chatDe = channel();
	private OnboardingTestbed testbed;
	private Welcomes welcomes;

	@Test
	void aVerifiedMember_IsWelcomedInTheFallbackChannel_MentioningOnlyThem() {
		setUp(new OnboardingSettings.Welcome(ChannelRef.of("chat"), Map.of(), false));

		testbed.getVerified().verify(MEMBER);

		ArgumentCaptor<MessageEmbed> embed = ArgumentCaptor.forClass(MessageEmbed.class);
		verify(chat).sendMessageEmbeds(embed.capture());
		assertEquals("onboarding.settings.welcome.title", embed.getValue().getTitle());
		assertEquals("onboarding.settings.welcome.description <@42>", embed.getValue().getDescription());
		assertEquals(NOW, embed.getValue().getTimestamp().toInstant());
		MessageCreateAction sent = chat.sendMessageEmbeds(embed.getValue());
		verify(sent).setAllowedMentions(List.of(MentionType.USER));
		verify(sent).mentionUsers(MEMBER);
	}

	@Test
	void aMember_IsWelcomedInTheChatOfTheirPrimaryLanguage() {
		setUp(new OnboardingSettings.Welcome(ChannelRef.of("chat"), Map.of(DiscordLocale.GERMAN, ChannelRef.of("chat-de")), false));
		speaks(DiscordLocale.GERMAN);

		testbed.getVerified().verify(MEMBER);

		verify(chatDe).sendMessageEmbeds(any(MessageEmbed.class));
		verify(chat, never()).sendMessageEmbeds(any(MessageEmbed.class));
	}

	@Test
	void aLanguageWithoutAChatOfItsOwn_IsWelcomedInTheFallbackChannel() {
		setUp(new OnboardingSettings.Welcome(ChannelRef.of("chat"), Map.of(DiscordLocale.GERMAN, ChannelRef.of("chat-de")), false));
		speaks(DiscordLocale.RUSSIAN);

		testbed.getVerified().verify(MEMBER);

		verify(chat).sendMessageEmbeds(any(MessageEmbed.class));
		verify(chatDe, never()).sendMessageEmbeds(any(MessageEmbed.class));
	}

	@Test
	void withoutWelcome_NobodyIsWelcomed() {
		setUp(new OnboardingSettings.Welcome());

		testbed.getVerified().verify(MEMBER);

		verify(chat, never()).sendMessageEmbeds(any(MessageEmbed.class));
		verify(chatDe, never()).sendMessageEmbeds(any(MessageEmbed.class));
	}

	@Test
	void aMemberWhoRejoins_IsNotWelcomedAgain() {
		setUp(new OnboardingSettings.Welcome(ChannelRef.of("chat"), Map.of(), false));
		testbed.getVerified().verify(MEMBER);

		testbed.getService().start(MEMBER, null).join();

		verify(chat, times(1)).sendMessageEmbeds(any(MessageEmbed.class));
	}

	@Test
	void anEarlierMember_IsWelcomedOnlyWhenTheSettingsSaySo() {
		setUp(new OnboardingSettings.Welcome(ChannelRef.of("chat"), Map.of(), false));
		testbed.getAskedSteps().askedAsEarlier(MEMBER);
		testbed.getVerified().verify(MEMBER);
		verify(chat, never()).sendMessageEmbeds(any(MessageEmbed.class));

		setUp(new OnboardingSettings.Welcome(ChannelRef.of("chat"), Map.of(), true));
		testbed.getAskedSteps().askedAsEarlier(MEMBER);
		testbed.getVerified().verify(MEMBER);
		verify(chat).sendMessageEmbeds(any(MessageEmbed.class));
	}

	private void setUp(OnboardingSettings.Welcome welcome) {
		OnboardingSettings settings = OnboardingSettings.builder().welcome(welcome).build();
		testbed = new OnboardingTestbed(settings, mock(MessageChannel.class), event -> welcomes.onVerified((MemberVerifiedEvent) event));
		when(testbed.getGuild().getChannelById(GuildMessageChannel.class, CHAT)).thenReturn(chat);
		when(testbed.getGuild().getChannelById(GuildMessageChannel.class, CHAT_DE)).thenReturn(chatDe);
		WelcomeChannels channels = new WelcomeChannels(OnboardingTestbed.provider(settings), testbed.getFluctlights(), atlas,
				new FixedHomeGuild(testbed.getGuild()));
		OnboardingEmbeds embeds = new OnboardingEmbeds(OnboardingTestbed.provider(settings), new KeyTextService(),
				new NativeLanguageNames(), new PlainEmbeds());
		welcomes = new Welcomes(OnboardingTestbed.provider(settings), testbed.getAskedSteps(), channels,
				embeds, Clock.fixed(NOW, ZoneOffset.UTC));
	}

	private void speaks(DiscordLocale language) {
		testbed.getFluctlights().put(Fluctlight.builder().user(testbed.getUser()).primaryLanguage(language).build());
	}

	private static GuildMessageChannel channel() {
		GuildMessageChannel channel = mock(GuildMessageChannel.class);
		MessageCreateAction sent = mock(MessageCreateAction.class);
		when(channel.sendMessageEmbeds(any(MessageEmbed.class))).thenReturn(sent);
		when(sent.setAllowedMentions(anyCollection())).thenReturn(sent);
		when(sent.mentionUsers(anyLong())).thenReturn(sent);

		return channel;
	}
}
