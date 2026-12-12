package me.whereareiam.yui.common.authority.layout;

import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.api.message.PlainEmbeds;
import me.whereareiam.yui.api.model.config.channels.Channels;
import me.whereareiam.yui.api.model.config.channels.DeclaredCategory;
import me.whereareiam.yui.api.model.config.channels.DeclaredChannel;
import me.whereareiam.yui.api.model.config.settings.Settings;
import me.whereareiam.yui.api.service.RecordingAuditService;
import me.whereareiam.yui.common.authority.StoredAuthority;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.channel.ChannelType;
import net.dv8tion.jda.api.entities.channel.concrete.Category;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.concrete.VoiceChannel;
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import net.dv8tion.jda.api.requests.restaction.ChannelAction;
import net.dv8tion.jda.api.requests.restaction.order.CategoryOrderAction;
import net.dv8tion.jda.api.requests.restaction.order.ChannelOrderAction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_SELF;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Bringing Discord in line with {@code channels.yml}: what is missing is made and remembered, what Yui made that left the
 * file waits to be deleted, and what is already gone is forgotten.
 */
class ChannelLayoutTest {
	private static final long GUILD = 1L;

	private StoredAuthority stored;
	private RecordingAuditService audit;
	private Guild guild;
	private ChannelLayout layout;

	@BeforeEach
	@SuppressWarnings("unchecked")
	void setUp() {
		stored = new StoredAuthority();
		audit = new RecordingAuditService();
		guild = mock(Guild.class);
		ChannelOrderAction categories = mock(ChannelOrderAction.class);
		when(categories.getCurrentOrder()).thenReturn(List.of());
		when(guild.modifyCategoryPositions()).thenReturn(categories);

		JDA jda = mock(JDA.class);
		when(jda.getGuildById(Long.toString(GUILD))).thenReturn(guild);
		Settings settings = new Settings();
		settings.setGuild(Long.toString(GUILD));
		settings.setLocale(DiscordLocale.ENGLISH_US);
		ObjectProvider<Settings> provider = mock(ObjectProvider.class);
		when(provider.getObject()).thenReturn(settings);
		layout = new ChannelLayout(jda, provider, stored, new NoTexts(),
				new AuthorityAudit(new KeyTextService(), audit, new PlainEmbeds()));
	}

	@Test
	void whatIsMissing_IsMadeAndRemembered() {
		Category category = category(20L);
		ChannelAction<Category> makeCategory = action(category);
		when(guild.createCategory("socialismus")).thenReturn(makeCategory);
		TextChannel help = channel(TextChannel.class, 21L, ChannelType.TEXT);
		ChannelAction<TextChannel> makeHelp = action(help);
		when(category.createTextChannel("s-help-ru")).thenReturn(makeHelp);

		Map<DeclaredKey, Long> ids = layout.apply(DeclaredLayout.of(channels()));

		assertEquals(Map.of(DeclaredKey.category("socialismus"), 20L, DeclaredKey.channel("s-help-ru"), 21L), ids);
		assertEquals(Map.of("category/socialismus", 20L, "channel/s-help-ru", 21L), stored.madeChannels());
		assertEquals(2, audit.recorded().size());
	}

	@Test
	void whatYuiMadeThatLeftTheFile_IsALeftover() {
		Category category = category(20L);
		when(guild.getCategoryById(20L)).thenReturn(category);
		TextChannel help = channel(TextChannel.class, 21L, ChannelType.TEXT);
		when(help.getName()).thenReturn("s-help-ru");
		when(help.getParentCategoryIdLong()).thenReturn(20L);
		when(guild.getGuildChannelById(21L)).thenReturn(help);
		VoiceChannel old = channel(VoiceChannel.class, 22L, ChannelType.VOICE);
		when(old.getName()).thenReturn("old-lobby");
		when(guild.getGuildChannelById(22L)).thenReturn(old);
		stored.madeChannel("category/socialismus", 20L);
		stored.madeChannel("channel/s-help-ru", 21L);
		stored.madeChannel("channel/old-lobby", 22L);
		stored.madeChannel("channel/gone", 23L);

		DeclaredLayout declared = DeclaredLayout.of(channels());
		layout.apply(declared);

		assertEquals(List.of(new ChannelLayout.Leftover(DeclaredKey.channel("old-lobby"), 22L, "old-lobby")), layout.leftovers(declared));
		assertTrue(stored.madeChannels().containsKey("channel/old-lobby"));
		assertFalse(stored.madeChannels().containsKey("channel/gone"));
		verify(guild, never()).createCategory(anyString());
		verify(old, never()).delete();
	}

	@Test
	void aChannelWhoseTypeChanged_IsMadeAnewAndTheOldOneWaits() {
		Category category = category(20L);
		when(guild.getCategoryById(20L)).thenReturn(category);
		VoiceChannel before = channel(VoiceChannel.class, 21L, ChannelType.VOICE);
		when(before.getName()).thenReturn("s-help-ru");
		when(guild.getGuildChannelById(21L)).thenReturn(before);
		stored.madeChannel("category/socialismus", 20L);
		stored.madeChannel("channel/s-help-ru", 21L);
		TextChannel now = channel(TextChannel.class, 30L, ChannelType.TEXT);
		ChannelAction<TextChannel> make = action(now);
		when(category.createTextChannel("s-help-ru")).thenReturn(make);

		DeclaredLayout declared = DeclaredLayout.of(channels());
		layout.apply(declared);

		assertEquals(30L, stored.madeChannels().get("channel/s-help-ru"));
		assertEquals(List.of(new ChannelLayout.Leftover(DeclaredKey.retired(21L), 21L, "s-help-ru")), layout.leftovers(declared));
	}

	@Test
	void letGo_ForgetsTheChannelAndLeavesItAsItIs() {
		stored.madeChannel("channel/old-lobby", 22L);
		stored.wroteOverwrites(22L, Set.of(7L));

		layout.letGo(new ChannelLayout.Leftover(DeclaredKey.channel("old-lobby"), 22L, "old-lobby"));

		assertTrue(stored.madeChannels().isEmpty());
		assertTrue(stored.overwrites(22L).isEmpty());
	}

	private static Channels channels() {
		DeclaredCategory socialismus = new DeclaredCategory();
		socialismus.setChannels(new LinkedHashMap<>(Map.of("s-help-ru", new DeclaredChannel())));
		Channels channels = new Channels();
		channels.setCategories(new LinkedHashMap<>(Map.of("socialismus", socialismus)));
		channels.setChannels(new LinkedHashMap<>());
		return channels;
	}

	private static Category category(long id) {
		Category category = mock(Category.class);
		when(category.getIdLong()).thenReturn(id);
		when(category.getName()).thenReturn("socialismus");
		when(category.getType()).thenReturn(ChannelType.CATEGORY);
		CategoryOrderAction order = mock(CategoryOrderAction.class);
		when(order.getCurrentOrder()).thenReturn(List.of());
		when(category.modifyTextChannelPositions()).thenReturn(order);
		when(category.modifyVoiceChannelPositions()).thenReturn(order);
		return category;
	}

	private static <T extends GuildChannel> T channel(Class<T> type, long id, ChannelType channelType) {
		T channel = mock(type);
		when(channel.getIdLong()).thenReturn(id);
		when(channel.getType()).thenReturn(channelType);
		return channel;
	}

	@SuppressWarnings("unchecked")
	private static <T extends GuildChannel> ChannelAction<T> action(T made) {
		ChannelAction<T> action = mock(ChannelAction.class, RETURNS_SELF);
		when(action.complete()).thenReturn(made);
		String mention = "<#" + made.getIdLong() + ">";
		when(made.getAsMention()).thenReturn(mention);
		return action;
	}
}
