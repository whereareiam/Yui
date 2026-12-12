package me.whereareiam.yui.common.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.common.Semantica;
import me.whereareiam.semantica.issue.Issue;
import me.whereareiam.yui.api.message.DeclaredTexts;
import me.whereareiam.yui.api.message.GeneratedWords;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.Words;
import me.whereareiam.yui.api.model.config.settings.Settings;
import me.whereareiam.yui.api.service.FluctlightService;
import me.whereareiam.yui.common.config.template.SettingsTemplate;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.ObjectProvider;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Yui's texts as Semantica serves them: the defaults the api's and common's jars carry, files over them, plugins'
 * layers and Discord's rendering.
 */
class SemanticaTextServiceTest {
	private static final Words WORDS = new GeneratedWords();
	private static final GreetingMessages GREETING = new GeneratedGreetingMessages();

	@TempDir
	Path folder;

	private Semantica semantica;
	private TextService texts;

	@BeforeEach
	@SuppressWarnings("unchecked")
	void setUp() throws IOException {
		write("messages/de/words.yml", "cancel: \"Abbrechen\"\n");
		List<DeclaredTexts> declared = List.of(new DeclaredTexts(TextService.class), new DeclaredTexts(MessageConfiguration.class));
		semantica = new MessageConfiguration().semantica(declared, folder.resolve("messages"));

		ObjectProvider<Settings> settings = mock(ObjectProvider.class);
		when(settings.getObject()).thenReturn(new SettingsTemplate().supply(new Settings()));
		texts = new SemanticaTextService(semantica, mock(ObjectProvider.class), settings);
	}

	@AfterEach
	void tearDown() {
		semantica.close();
	}

	@Test
	void everyDefaultText_IsAValidMessage() {
		List<Issue> issues = semantica.getCatalog().getIssues();

		assertTrue(issues.isEmpty(), () -> "Issues: " + issues);
	}

	@Test
	void theDefaultsOfEachModule_AreRead() {
		String transcript = texts.resolve(new GeneratedConversationMessages().transcript("onboarding"));

		assertEquals("Cancel", texts.resolve(WORDS.cancel(), DiscordLocale.ENGLISH_US));
		assertEquals("Transcript of the onboarding conversation", transcript);
	}

	@Test
	void aFile_OverridesTheDefaultInItsLocale() {
		assertEquals("Abbrechen", texts.resolve(WORDS.cancel(), DiscordLocale.GERMAN));
		assertEquals("Cancel", texts.resolve(WORDS.cancel(), DiscordLocale.FRENCH));
	}

	@Test
	void values_AreInsertedWhileTheTextKeepsItsMarkdown() {
		String closing = texts.resolve(new GeneratedConversationMessages().close().description(30), DiscordLocale.ENGLISH_US);

		assertEquals("This conversation will be closed in *30* seconds. Write here or press Keep open to keep it.", closing);
	}

	@Test
	void values_AreEscapedForDiscord() {
		String joined = texts.resolve(new GeneratedAuditMessages().member().join().description("**Bob**"), DiscordLocale.ENGLISH_US);

		assertEquals("\\*\\*Bob\\*\\* joined the server", joined);
	}

	@Test
	void aPlugin_HasItsDefaultsAndItsFolder_UntilItIsRemoved() throws IOException {
		write("plugins/greeting/messages/de/hello.yml", "reply: \"Hallo {name}\"\n");
		PluginTextLayers plugins = new PluginTextLayers(semantica);

		plugins.add("greeting", GreetingMessages.class, folder.resolve("plugins/greeting/messages"));

		assertEquals("Hello Asuna", texts.resolve(GREETING.reply("Asuna"), DiscordLocale.ENGLISH_US));
		assertEquals("Hallo Asuna", texts.resolve(GREETING.reply("Asuna"), DiscordLocale.GERMAN));
		assertEquals("Abbrechen", texts.resolve(WORDS.cancel(), DiscordLocale.GERMAN));

		plugins.remove("greeting");

		assertFalse(texts.has(GREETING.reply("Asuna")));
		assertTrue(texts.has(WORDS.cancel()));
	}

	@Test
	void aKey_MayBeANumber_AsThePlaceOfAPostsButton() throws IOException {
		write("plugins/greeting/messages/en-US/posts/server.yml", "guide:\n  buttons:\n    0: \"Open a ticket\"\n");
		new PluginTextLayers(semantica).add("greeting", GreetingMessages.class, folder.resolve("plugins/greeting/messages"));
		Message label = Message.of("greeting.posts.server.guide.buttons.0");

		assertTrue(texts.has(label));
		assertEquals("Open a ticket", texts.resolve(label, DiscordLocale.ENGLISH_US));
		assertFalse(texts.has(Message.of("greeting.posts.server.guide.buttons.1")));
	}

	private void write(String path, String content) throws IOException {
		Path file = folder.resolve(path);
		Files.createDirectories(file.getParent());
		Files.writeString(file, content);
	}
}
