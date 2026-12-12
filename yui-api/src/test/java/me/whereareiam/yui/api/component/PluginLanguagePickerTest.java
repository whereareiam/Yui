package me.whereareiam.yui.api.component;

import me.whereareiam.yui.api.model.ComponentAttributes;
import me.whereareiam.yui.api.model.Fluctlight;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

/**
 * A plugin's picker makes Yui's buttons under the plugin's id, so its own listener hears them.
 */
class PluginLanguagePickerTest {
	private final LanguagePicker picker = new PluginLanguagePicker("onboarding", new PlainLanguagePicker(List.of(DiscordLocale.GERMAN)));
	private final Fluctlight reader = Fluctlight.builder().user(mock(User.class)).primaryLanguage(DiscordLocale.ENGLISH_US).build();

	@Test
	void buttons_AreQualifiedWithThePluginsId() {
		List<Button> buttons = picker.buttons("language", List.of(DiscordLocale.GERMAN), reader, ComponentAttributes.empty());

		assertEquals("onboarding:language#de", buttons.getFirst().getCustomId());
	}

	@Test
	void aPathWithAnOwner_IsLeftAsItIs() {
		List<Button> buttons = picker.buttons("yui:language", List.of(DiscordLocale.GERMAN), reader, ComponentAttributes.empty());

		assertEquals("yui:language#de", buttons.getFirst().getCustomId());
	}

	@Test
	void offered_IsYuisOffer() {
		assertEquals(List.of(DiscordLocale.GERMAN), picker.offered(language -> true));
	}
}
