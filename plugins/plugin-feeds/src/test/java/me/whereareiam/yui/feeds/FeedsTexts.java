package me.whereareiam.yui.feeds;

import lombok.Getter;
import me.whereareiam.semantica.common.Semantica;
import me.whereareiam.semantica.syntax.Syntax;
import me.whereareiam.yui.api.config.ConfigPath;
import me.whereareiam.yui.api.message.DeclaredTexts;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.config.Settings;
import me.whereareiam.yui.api.model.config.style.Palette;
import me.whereareiam.yui.api.model.config.style.embed.EmbedStyle;
import me.whereareiam.yui.api.service.FluctlightService;
import me.whereareiam.yui.common.config.template.SettingsTemplate;
import me.whereareiam.yui.common.config.template.style.EmbedsTemplate;
import me.whereareiam.yui.common.config.template.style.PaletteTemplate;
import me.whereareiam.yui.common.message.MessageConfiguration;
import me.whereareiam.yui.common.message.PluginTextLayers;
import me.whereareiam.yui.common.message.SemanticaTextService;
import me.whereareiam.yui.common.message.embed.ConfiguredEmbeds;
import me.whereareiam.yui.common.message.embed.EmbedCatalog;
import me.whereareiam.yui.common.message.embed.EmbedFilling;
import me.whereareiam.yui.feeds.post.FeedEmbeds;
import org.springframework.beans.factory.ObjectProvider;

import java.nio.file.Path;
import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Yui's texts and embeds as a running Feeds has them, in English: Yui's and Feeds' messages through Semantica, the
 * default style and palette, and Feeds' own embeds; for tests that read what a post says.
 */
@Getter
public final class FeedsTexts implements AutoCloseable {
	private final Semantica semantica;
	private final TextService texts;
	private final ConfiguredEmbeds embeds;

	public FeedsTexts() {
		this(new EmbedsTemplate().supply(new EmbedStyle()));
	}

	/**
	 * @param style {@code style/embeds.yml} as a test writes it
	 */
	public FeedsTexts(EmbedStyle style) {
		Syntax syntax = new MessageConfiguration().syntax();
		List<DeclaredTexts> declared = List.of(new DeclaredTexts(TextService.class), new DeclaredTexts(MessageConfiguration.class));
		semantica = new MessageConfiguration().semantica(declared, syntax, ConfigPath.of(Path.of("build", "no-messages")));
		new PluginTextLayers(semantica).add(Feeds.ID, Feeds.class, ConfigPath.of(Path.of("build", "no-messages")));

		texts = new SemanticaTextService(semantica, syntax, provider(FluctlightService.class, null),
				provider(Settings.class, new SettingsTemplate().supply(new Settings())));
		ObjectProvider<Palette> palette = provider(Palette.class, new PaletteTemplate().supply(new Palette()));
		EmbedCatalog catalog = new EmbedCatalog(provider(EmbedStyle.class, style));
		embeds = new ConfiguredEmbeds(catalog, new EmbedFilling(texts, palette), texts, palette);
		embeds.add(Feeds.ID, new FeedEmbeds().embeds());
	}

	@Override
	public void close() {
		semantica.close();
	}

	@SuppressWarnings("unchecked")
	private static <T> ObjectProvider<T> provider(Class<T> type, T bean) {
		ObjectProvider<T> provider = mock(ObjectProvider.class);
		when(provider.getObject()).thenReturn(bean);

		return provider;
	}
}
