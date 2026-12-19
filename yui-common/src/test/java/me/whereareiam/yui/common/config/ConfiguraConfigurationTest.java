package me.whereareiam.yui.common.config;

import me.whereareiam.configura.Configura;
import me.whereareiam.configura.exception.ConfigException;
import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.atlas.ref.CategoryRef;
import me.whereareiam.yui.api.atlas.ref.ChannelRef;
import me.whereareiam.yui.api.atlas.ref.RoleRef;
import me.whereareiam.yui.api.model.command.CommandDefinition;
import me.whereareiam.yui.api.model.config.Commands;
import me.whereareiam.yui.api.model.config.Conversations;
import me.whereareiam.yui.api.model.config.audit.AuditTrail;
import me.whereareiam.yui.api.model.config.languages.Languages;
import me.whereareiam.yui.api.model.config.settings.Settings;
import me.whereareiam.yui.api.model.config.style.Palette;
import me.whereareiam.yui.api.model.config.style.StyleColor;
import me.whereareiam.yui.api.model.config.style.embed.Embed;
import me.whereareiam.yui.api.model.config.style.embed.EmbedStyle;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.api.type.AuditCategory;
import me.whereareiam.yui.api.type.ConfigurationType;
import me.whereareiam.yui.api.type.DiscordKind;
import me.whereareiam.yui.api.type.authority.AccessLevel;
import me.whereareiam.yui.api.type.update.UpdateCheck;
import me.whereareiam.yui.api.type.update.UpdateWarning;
import me.whereareiam.yui.common.config.template.ConversationsTemplate;
import me.whereareiam.yui.common.config.template.SettingsTemplate;
import me.whereareiam.yui.common.config.template.style.EmbedsTemplate;
import me.whereareiam.yui.common.config.template.style.PaletteTemplate;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.awt.Color;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Reads files the way Yui's providers do, through the instance {@link ConfiguraConfiguration} builds.
 */
class ConfiguraConfigurationTest {
	@TempDir
	Path folder;

	private Configura configura;

	@BeforeEach
	void setUp() {
		configura = ConfiguraConfiguration.build(ConfigurationType.YAML, MappedAtlas::empty);
	}

	@Test
	void settings_KeepWhatTheFileSaysAndTakeDefaultsForTheRest() throws IOException {
		write("settings.yml", """
				guild: "856839365938118698"
				locale: de
				updater:
				  interval: 1h30m
				  warn: [updates, devBuilds]
				""");

		Settings settings = configura.merge(file("settings"), new SettingsTemplate().supply(new Settings()));

		assertEquals("856839365938118698", settings.getGuild());
		assertEquals(DiscordLocale.GERMAN, settings.getLocale());
		assertEquals(5400, settings.getUpdater().getInterval().getSeconds());
		assertEquals(Set.of(UpdateWarning.UPDATES, UpdateWarning.DEV_BUILDS), settings.getUpdater().getWarn());
		assertEquals(Set.of(UpdateCheck.YUI, UpdateCheck.PLUGINS), settings.getUpdater().getCheck());
		assertNull(settings.getToken());
	}

	@Test
	void commands_ReadTheirRequiresInConditiasForm() throws IOException {
		write("commands.yml", """
				commands:
				  clear:
				    enabled: true
				    requires:
				      - audience: moderator
				      - channel-type: [text, thread]
				    cooldown:
				      enabled: true
				      duration: 10s
				""");

		Commands commands = configura.merge(file("commands"), new Commands());
		CommandDefinition clear = commands.getCommands().get("clear");

		assertEquals(2, clear.getRequires().getConditions().items().size());
		assertEquals(10, clear.getCooldown().getDuration().getSeconds());
	}

	@Test
	void languages_AreKeyedByLocaleInTheFilesOrder() throws IOException {
		write("languages.yml", """
				de:
				  emoji: "🇩🇪"
				en-US:
				  emoji: "🇺🇸"
				  role: "200"
				""");

		Languages languages = configura.merge(file("languages"), new Languages());

		assertEquals(List.of(DiscordLocale.GERMAN, DiscordLocale.ENGLISH_US), List.copyOf(languages.all().keySet()));
		assertEquals("200", languages.get(DiscordLocale.ENGLISH_US).orElseThrow().getRole().getText());
		assertNull(languages.get(DiscordLocale.GERMAN).orElseThrow().getRole());
	}

	@Test
	void references_AreCheckedAgainstAtlasWhenTheFileIsRead() throws IOException {
		Configura named = ConfiguraConfiguration.build(ConfigurationType.YAML, () -> MappedAtlas.empty()
				.with("russian", DiscordKind.ROLE, 1206929308355137597L)
				.with("staff", DiscordKind.ROLE, 1L, 2L)
				.with("conversations", DiscordKind.CATEGORY, 3L, 4L, 5L));
		write("languages.yml", """
				ru:
				  role: russian
				de:
				  role: "1206929557987401740"
				""");
		write("conversations.yml", """
				defaults:
				  staff: staff
				  channel:
				    categories: conversations
				  voice:
				    limit: 5
				    access:
				      - level: voice
				""");

		Languages languages = named.merge(file("languages"), new Languages());
		Conversations conversations = named.merge(file("conversations"), new ConversationsTemplate().supply(new Conversations()));

		assertEquals(RoleRef.of("russian"), languages.get(DiscordLocale.RUSSIAN).orElseThrow().getRole());
		assertEquals(List.of(CategoryRef.of("conversations")), conversations.getDefaults().getChannel().getCategories());
		assertEquals(5, conversations.getDefaults().getVoice().getLimit());
		assertEquals(AccessLevel.VOICE, conversations.getDefaults().getVoice().getAccess().getFirst().getLevel());
		assertEquals(Duration.parse("1m"), conversations.getDefaults().getVoice().getEmpty());
		assertEquals(List.of(RoleRef.of("staff")), conversations.getDefaults().getStaff());
	}

	@Test
	void aNameAtlasDoesNotKnow_StopsTheFile() throws IOException {
		write("languages.yml", "ru:\n  role: russian\n");

		ConfigException failure = assertThrows(ConfigException.class, () -> configura.merge(file("languages"), new Languages()));
		assertTrue(String.valueOf(failure.getMessage()).contains("russian") || String.valueOf(failure.getCause()).contains("russian"),
				String.valueOf(failure.getMessage()));
	}

	@Test
	void aNameOfSeveral_IsRefusedWhereOneGoes() throws IOException {
		MappedAtlas atlas = MappedAtlas.empty().with("staff", DiscordKind.ROLE, 1L, 2L);
		Configura named = ConfiguraConfiguration.build(ConfigurationType.YAML, () -> atlas);
		write("languages.yml", "ru:\n  role: staff\n");

		assertThrows(ConfigException.class, () -> named.merge(file("languages"), new Languages()));
	}

	@Test
	void languages_ThatAreNoLocale_StopTheFile() throws IOException {
		write("languages.yml", "german:\n  emoji: x\n");

		assertThrows(ConfigException.class, () -> configura.merge(file("languages"), new Languages()));
	}

	@Test
	void audit_PostsCategoriesAndSendsEntriesElsewhereOrNowhere() throws IOException {
		write("audit.yml", """
				categories:
				  members:
				    channel: "100"
				  system:
				    channel: "300"
				entries:
				  member.leave: off
				  onboarding.failed: system
				""");

		AuditTrail trail = configura.merge(file("audit"), new AuditTrail());

		assertEquals(Optional.of(ChannelRef.of("100")), trail.channel(AuditCategory.MEMBERS, "member.join"));
		assertEquals(Optional.empty(), trail.channel(AuditCategory.MEMBERS, "member.leave"));
		assertEquals(Optional.of(ChannelRef.of("300")), trail.channel(AuditCategory.MODERATION, "onboarding.failed"));
		assertEquals(Optional.empty(), trail.channel(AuditCategory.MODERATION, "member.kick"));
	}

	@Test
	void palette_NamesItsColoursAndKeepsYuisOwn() throws IOException {
		write("palette.yml", "violet: \"#8A5CF6\"\nred: \"#E03131\"\n");

		Palette palette = configura.merge(file("palette"), new PaletteTemplate().supply(new Palette()));

		assertEquals(new Color(0x8A5CF6), palette.get("violet").orElseThrow());
		assertEquals(new Color(0xE03131), palette.get("red").orElseThrow());
		assertEquals(new Color(0xB57E3F), palette.get("brand").orElseThrow());
	}

	@Test
	void embeds_TakeAPaletteNameOrAHex_KeepWhatTheFileLeavesOut_AndAddTheFilesOwn() throws IOException {
		write("embeds.yml", """
				error:
				  color: "#E03131"
				  thumbnail: "https://example.org/x.png"
				info:
				  color: violet
				"feeds:star":
				  extends: info
				  author: { name: "{sender}", url: "{sender.url}" }
				  title: "[{project}] New star added"
				""");

		EmbedStyle style = configura.merge(file("embeds"), new EmbedsTemplate().supply(new EmbedStyle()));

		Embed error = style.get("error").orElseThrow();
		assertEquals(new StyleColor.Hex(0xE03131), error.getColor());
		assertEquals("https://example.org/x.png", error.getThumbnail());
		assertEquals("{@embeds.error.footer}", Objects.requireNonNull(error.getFooter()).getText());
		assertEquals(StyleColor.named("violet"), style.get("info").orElseThrow().getColor());
		assertEquals(StyleColor.named("brand"), style.get("primary").orElseThrow().getColor());

		Embed star = style.get("feeds:star").orElseThrow();
		assertEquals("info", star.getBase());
		assertEquals("{sender.url}", Objects.requireNonNull(star.getAuthor()).getUrl());
		assertEquals("[{project}] New star added", star.getTitle());
	}

	private void write(String name, String content) throws IOException {
		Files.writeString(folder.resolve(name), content);
	}

	private String file(String name) {
		return folder.resolve(name).toString();
	}
}
