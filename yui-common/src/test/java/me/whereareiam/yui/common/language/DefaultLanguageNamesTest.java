package me.whereareiam.yui.common.language;

import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.api.message.NoTexts;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.model.config.languages.Language;
import me.whereareiam.yui.api.model.config.languages.Languages;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

/**
 * A language is shown by its emoji when Discord takes it, else by its name: its text in the reader's language, else
 * Discord's name for it.
 */
class DefaultLanguageNamesTest {
	private final Fluctlight reader = Fluctlight.builder().user(mock(User.class)).primaryLanguage(DiscordLocale.RUSSIAN).build();

	@Test
	void name_IsTheTextOfLanguagesYml() {
		DefaultLanguageNames names = names(new KeyTextService());

		assertEquals("languages.de.name", names.name(DiscordLocale.GERMAN, reader));
	}

	@Test
	void withoutAText_TheNameIsDiscords() {
		assertEquals("Deutsch", names(new NoTexts()).name(DiscordLocale.GERMAN, reader));
	}

	@Test
	void theServersName_FallsBackTheSameWay() {
		assertEquals("languages.de.name", names(new KeyTextService()).name(DiscordLocale.GERMAN));
		assertEquals("Deutsch", names(new NoTexts()).name(DiscordLocale.GERMAN));
	}

	@Test
	void emoji_IsTheOneOfLanguagesYml() {
		assertEquals(Emoji.fromUnicode("🇩🇪"), names(new KeyTextService()).emoji(DiscordLocale.GERMAN).orElseThrow());
	}

	@Test
	void anEmojiDiscordDoesNotTake_CountsAsNone() {
		assertTrue(names(new KeyTextService()).emoji(DiscordLocale.FRENCH).isEmpty());
	}

	@Test
	void aLanguageWithoutEmoji_HasNone() {
		assertTrue(names(new KeyTextService()).emoji(DiscordLocale.ENGLISH_US).isEmpty());
	}

	private static DefaultLanguageNames names(TextService texts) {
		Languages languages = new Languages(Map.of(
				DiscordLocale.GERMAN, language("🇩🇪"),
				DiscordLocale.FRENCH, language("U+ZZZZ"),
				DiscordLocale.ENGLISH_US, language(null)
		));
		StaticListableBeanFactory beans = new StaticListableBeanFactory(Map.of("languages", languages));

		return new DefaultLanguageNames(beans.getBeanProvider(Languages.class), texts);
	}

	private static Language language(String emoji) {
		Language language = new Language();
		language.setEmoji(emoji);

		return language;
	}
}
