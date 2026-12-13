package me.whereareiam.yui.common.language;

import me.whereareiam.yui.api.language.LanguageNames;
import me.whereareiam.yui.api.model.ComponentAttributes;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.persistence.core.fluctlight.LanguagePersistence;
import me.whereareiam.yui.api.service.IdleInteractionService;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The picker offers the stored languages, shows each by its emoji or its name, carries its locale and what the caller
 * gives, and reads the picked language back.
 */
class DefaultLanguagePickerTest {
	private final IdleInteractionService interactions = new IdleInteractionService();
	private final Fluctlight reader = Fluctlight.builder().user(mock(User.class)).primaryLanguage(DiscordLocale.ENGLISH_US).build();
	private final DefaultLanguagePicker picker = new DefaultLanguagePicker(interactions, new Stored(), new GermanEmoji());

	@Test
	void offered_IsTheStoredLanguagesThatPass() {
		assertEquals(List.of(DiscordLocale.GERMAN), picker.offered(language -> language != DiscordLocale.ENGLISH_US));
	}

	@Test
	void aLanguageWithAnEmoji_ShowsIt_AndOneWithout_ItsName() {
		List<Button> buttons = picker.buttons("test:language", List.of(DiscordLocale.GERMAN, DiscordLocale.ENGLISH_US), reader,
				ComponentAttributes.empty());

		assertEquals(Emoji.fromUnicode("🇩🇪"), buttons.getFirst().getEmoji());
		assertEquals("English, US", buttons.getLast().getLabel());
	}

	@Test
	void aButton_CarriesItsLanguageAndTheAttributes() {
		ComponentAttributes attributes = ComponentAttributes.builder().onlyFor(42L).build();
		Button button = picker.buttons("test:language", List.of(DiscordLocale.GERMAN), reader, attributes).getFirst();

		ButtonInteractionEvent event = clicked(button);

		assertEquals(Optional.of(DiscordLocale.GERMAN), picker.picked(event));
		assertTrue(interactions.getAttributes(event).check().isPresent());
	}

	@Test
	void aButtonThatCarriesNothing_PicksNothing() {
		ButtonInteractionEvent event = mock(ButtonInteractionEvent.class);
		when(event.getComponentId()).thenReturn("test:language");

		assertTrue(picker.picked(event).isEmpty());
	}

	private static ButtonInteractionEvent clicked(Button button) {
		ButtonInteractionEvent event = mock(ButtonInteractionEvent.class);
		when(event.getComponentId()).thenReturn(button.getCustomId());

		return event;
	}

	/** The languages stored from languages.yml: German, a gap, English. */
	private static final class Stored implements LanguagePersistence {
		@Override
		public void addLanguage(@NotNull DiscordLocale locale) {
			throw new UnsupportedOperationException();
		}

		@Override
		public void removeLanguage(@NotNull DiscordLocale locale) {
			throw new UnsupportedOperationException();
		}

		@Override
		public boolean languageExists(@NotNull DiscordLocale locale) {
			return getAvailableLanguages().contains(locale);
		}

		@Override
		public @NotNull List<DiscordLocale> getAvailableLanguages() {
			return Arrays.asList(DiscordLocale.GERMAN, null, DiscordLocale.ENGLISH_US);
		}
	}

	/** Names every language by Discord's name; only German has an emoji. */
	private static final class GermanEmoji implements LanguageNames {
		@Override
		public @NotNull String name(@NotNull DiscordLocale language, @NotNull Fluctlight reader) {
			return name(language);
		}

		@Override
		public @NotNull String name(@NotNull DiscordLocale language) {
			return language.getNativeName();
		}

		@Override
		public @NotNull Optional<Emoji> emoji(@NotNull DiscordLocale language) {
			return language == DiscordLocale.GERMAN ? Optional.of(Emoji.fromUnicode("🇩🇪")) : Optional.empty();
		}
	}
}
