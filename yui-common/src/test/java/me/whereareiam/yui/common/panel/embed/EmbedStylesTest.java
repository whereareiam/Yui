package me.whereareiam.yui.common.panel.embed;

import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.api.style.embed.model.config.Embed;
import me.whereareiam.yui.api.style.embed.model.config.EmbedStyle;
import me.whereareiam.yui.api.style.model.config.Palette;
import me.whereareiam.yui.api.style.model.config.StyleColor;
import me.whereareiam.yui.common.message.embed.ConfiguredEmbeds;
import me.whereareiam.yui.common.message.embed.EmbedCatalog;
import me.whereareiam.yui.common.message.embed.EmbedFilling;
import me.whereareiam.yui.common.style.config.EmbedsTemplate;
import me.whereareiam.yui.common.style.config.PaletteTemplate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.support.StaticListableBeanFactory;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Which embeds of {@code style/embeds.yml} the menu of {@code /embed} offers, and in which it edits a message.
 */
class EmbedStylesTest {
	private final EmbedStyles styles = styles();

	@Test
	void theMenu_OffersYuisKinds_ThenTheFilesOwn_WithoutAPlugins() {
		assertEquals(List.of("primary", "secondary", "success", "warning", "error", "info", "event"), styles.names());
	}

	@Test
	void aMessage_IsEditedInTheStyleOfItsColour() {
		assertEquals(Optional.of("event"), styles.colored(0x123456));
		assertEquals(Optional.empty(), styles.colored(0x654321));
	}

	private static EmbedStyles styles() {
		Embed event = new Embed();
		event.setColor(StyleColor.hex("#123456"));
		Map<String, Embed> file = new LinkedHashMap<>(new EmbedsTemplate().supply(new EmbedStyle()).all());
		file.put("feeds:star", new Embed());
		file.put("event", event);

		StaticListableBeanFactory beans = new StaticListableBeanFactory();
		beans.addBean("style", new EmbedStyle(file));
		beans.addBean("palette", new PaletteTemplate().supply(new Palette()));
		ObjectProvider<Palette> palette = beans.getBeanProvider(Palette.class);
		EmbedCatalog catalog = new EmbedCatalog(beans.getBeanProvider(EmbedStyle.class));
		KeyTextService texts = new KeyTextService();

		return new EmbedStyles(catalog, new ConfiguredEmbeds(catalog, new EmbedFilling(texts, palette), texts, palette));
	}
}
