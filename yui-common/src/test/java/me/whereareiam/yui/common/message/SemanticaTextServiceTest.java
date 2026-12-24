package me.whereareiam.yui.common.message;

import me.whereareiam.semantica.Content;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.Value;
import me.whereareiam.semantica.catalog.Layer;
import me.whereareiam.semantica.common.Semantica;
import me.whereareiam.semantica.issue.Issue;
import me.whereareiam.semantica.source.file.ClasspathSource;
import me.whereareiam.semantica.source.file.FileSource;
import me.whereareiam.semantica.syntax.Syntax;
import me.whereareiam.yui.api.config.ConfigPath;
import me.whereareiam.yui.api.message.DeclaredTexts;
import me.whereareiam.yui.api.message.GeneratedWords;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.Words;
import me.whereareiam.yui.api.model.config.Settings;
import me.whereareiam.yui.common.configuration.settings.SettingsTemplate;
import me.whereareiam.yui.common.conversation.closing.GeneratedConversationMessages;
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
import java.util.Locale;
import java.util.Map;
import java.util.Set;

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
	private static final Path TRANSLATIONS = Path.of("src/main/resources/META-INF/semantica");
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
		Syntax syntax = new MessageConfiguration().syntax();
		semantica = new MessageConfiguration().semantica(declared, syntax, ConfigPath.of(folder));

		ObjectProvider<Settings> settings = mock(ObjectProvider.class);
		when(settings.getObject()).thenReturn(new SettingsTemplate().supply(new Settings()));
		texts = new SemanticaTextService(semantica, syntax, mock(ObjectProvider.class), settings);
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

	/**
	 * A module's translations are resources, which a test has beside the compiled classes and not in them, so they are
	 * read from their folder here.
	 */
	@Test
	void everyShippedTranslation_IsAValidMessage() {
		try (Semantica shipped = Semantica.builder()
				.syntax(new MessageConfiguration().syntax())
				.defaultLocale(MessageConfiguration.ENGLISH)
				.layer(Layer.of(ClasspathSource.of(TextService.class, MessageConfiguration.TEXTS), Layer.DEFAULTS))
				.layer(Layer.of(ClasspathSource.of(MessageConfiguration.class, MessageConfiguration.TEXTS), Layer.DEFAULTS))
				.layer(Layer.of(FileSource.of(TRANSLATIONS, MessageConfiguration.TEXTS), Layer.OVERRIDES))
				.build()) {
			List<Issue> issues = shipped.getCatalog().getIssues();

			assertTrue(shipped.getCatalog().getLocales().contains(Locale.forLanguageTag("ru")));
			assertTrue(issues.isEmpty(), () -> "Issues: " + issues);
		}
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
	void aConfigsText_InsertsDottedValues_ChoosesByThem_AndReferencesTexts() {
		Content title = Content.of("[{project.name}:{branch}] {commits.count, plural, one {# new commit} other {# new commits}}");
		Map<String, Value> values = Map.of(
				"project.name", Value.text("Yui"),
				"branch", Value.text("dev"),
				"commits.count", Value.number(3)
		);

		assertEquals("[Yui:dev] 3 new commits", texts.resolve(title, values));
		assertEquals("Cancel now", texts.resolve(Content.of("{@words.cancel} now"), Map.of()));
	}

	@Test
	void aConfigsText_EscapesItsValuesForDiscord_UnlessAskedPlain() {
		Content author = Content.of("{sender}");
		Map<String, Value> values = Map.of("sender", Value.text("**Bob**"));

		assertEquals("\\*\\*Bob\\*\\*", texts.resolve(author, values));
		assertEquals("**Bob**", texts.plain(author, values));
	}

	@Test
	void aConfigsText_HasFaults_ForBrokenSyntax_AMissingText_AndAValueNothingGives() {
		assertEquals(List.of(), texts.faults(Content.of("{sender} {sender.url}"), Set.of("sender", "sender.url")::contains));
		List<String> labels = texts.faults(Content.of("{sender} {labels}"), Set.of("sender")::contains);

		assertEquals(List.of("{labels} is a value nothing gives"), labels);
		assertEquals(1, texts.faults(Content.of("{sender"), name -> true).size());
		assertEquals(1, texts.faults(Content.of("{@words.nothing}"), name -> true).size());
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

		plugins.add("greeting", GreetingMessages.class, ConfigPath.of(folder).resolve("plugins/greeting/messages"));

		assertEquals("Hello Asuna", texts.resolve(GREETING.reply("Asuna"), DiscordLocale.ENGLISH_US));
		assertEquals("Hallo Asuna", texts.resolve(GREETING.reply("Asuna"), DiscordLocale.GERMAN));
		assertEquals("Abbrechen", texts.resolve(WORDS.cancel(), DiscordLocale.GERMAN));

		plugins.remove("greeting");

		assertFalse(texts.has(GREETING.reply("Asuna")));
		assertTrue(texts.has(WORDS.cancel()));
	}

	@Test
	void aLanguageInOneFile_HoldsItsSubjectsAsTheFirstLevel() throws IOException {
		write("plugins/greeting/messages/de.yml", "hello:\n  reply: \"Hallo {name}\"\n");
		write("plugins/greeting/messages/ru/hello.yml", "reply: \"Привет, {name}\"\n");

		new PluginTextLayers(semantica).add("greeting", GreetingMessages.class, ConfigPath.of(folder).resolve("plugins/greeting/messages"));

		assertEquals("Hallo Asuna", texts.resolve(GREETING.reply("Asuna"), DiscordLocale.GERMAN));
		assertEquals("Привет, Asuna", texts.resolve(GREETING.reply("Asuna"), DiscordLocale.RUSSIAN));
	}

	@Test
	void aKey_MayBeANumber_AsThePlaceOfAPostsButton() throws IOException {
		write("plugins/greeting/messages/en-US/posts/server.yml", "guide:\n  buttons:\n    0: \"Open a ticket\"\n");
		new PluginTextLayers(semantica).add("greeting", GreetingMessages.class, ConfigPath.of(folder).resolve("plugins/greeting/messages"));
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
