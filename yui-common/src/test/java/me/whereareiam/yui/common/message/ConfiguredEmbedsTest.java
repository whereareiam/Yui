package me.whereareiam.yui.common.message;

import me.whereareiam.yui.api.Reloadable;
import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.api.model.config.style.Palette;
import me.whereareiam.yui.api.model.config.style.StyleColor;
import me.whereareiam.yui.api.model.config.style.embed.EmbedStyle;
import me.whereareiam.yui.common.config.template.style.EmbedsTemplate;
import me.whereareiam.yui.common.config.template.style.PaletteTemplate;
import me.whereareiam.yui.common.service.lifecycle.ReloadableProvider;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.support.StaticListableBeanFactory;

import java.awt.Color;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ConfiguredEmbedsTest {
	private final StaticListableBeanFactory beans = new StaticListableBeanFactory();
	private final ReloadableProvider reloadables = new ReloadableProvider();

	@Test
	void anEmbed_TakesTheColourItsKindNamesInThePalette() {
		EmbedStyle style = new EmbedsTemplate().supply(new EmbedStyle());
		Palette palette = new PaletteTemplate().supply(new Palette());

		ConfiguredEmbeds embeds = embeds(palette, style);

		assertEquals(palette.resolve(style.getError().getColor()), embeds.error().build().getColor());
	}

	@Test
	void embedsWhoseColourIsNotInThePalette_AreRefused() {
		EmbedStyle style = new EmbedsTemplate().supply(new EmbedStyle());
		style.getInfo().setColor(StyleColor.named("violet"));
		Palette palette = new PaletteTemplate().supply(new Palette());

		IllegalStateException refused = assertThrows(IllegalStateException.class, () -> embeds(palette, style));
		assertEquals("style/embeds.yml: info.color names no colour 'violet' in style/palette.yml", refused.getMessage());
	}

	@Test
	void aReload_ReadsTheStyleAsItStandsThen() {
		EmbedStyle style = new EmbedsTemplate().supply(new EmbedStyle());
		Palette palette = new PaletteTemplate().supply(new Palette());
		ConfiguredEmbeds embeds = embeds(palette, style);

		style.getInfo().setColor(StyleColor.hex("#8A5CF6"));
		reloadables.getAll().forEach(Reloadable::reload);

		assertEquals(new Color(0x8A5CF6), embeds.info().build().getColor());
	}

	private ConfiguredEmbeds embeds(Palette palette, EmbedStyle style) {
		beans.addBean("palette", palette);
		beans.addBean("style", style);
		ObjectProvider<Palette> palettes = beans.getBeanProvider(Palette.class);
		ObjectProvider<EmbedStyle> styles = beans.getBeanProvider(EmbedStyle.class);

		return new ConfiguredEmbeds(palettes, styles, new KeyTextService(), reloadables);
	}
}
