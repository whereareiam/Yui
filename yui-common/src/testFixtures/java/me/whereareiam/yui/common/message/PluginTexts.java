package me.whereareiam.yui.common.message;

import lombok.Getter;
import me.whereareiam.semantica.catalog.Layer;
import me.whereareiam.semantica.common.Semantica;
import me.whereareiam.semantica.source.file.ClasspathSource;
import me.whereareiam.semantica.source.file.FileSource;
import me.whereareiam.semantica.syntax.Syntax;
import me.whereareiam.yui.api.config.ConfigPath;
import me.whereareiam.yui.api.message.DeclaredTexts;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.EmbedDefaults;
import me.whereareiam.yui.api.model.config.Settings;
import me.whereareiam.yui.api.service.FluctlightService;
import me.whereareiam.yui.api.service.InMemoryFluctlightService;
import me.whereareiam.yui.api.style.embed.model.config.EmbedStyle;
import me.whereareiam.yui.api.style.model.config.Palette;
import me.whereareiam.yui.common.configuration.settings.SettingsTemplate;
import me.whereareiam.yui.common.message.embed.ConfiguredEmbeds;
import me.whereareiam.yui.common.message.embed.EmbedCatalog;
import me.whereareiam.yui.common.message.embed.EmbedFilling;
import me.whereareiam.yui.common.style.config.EmbedsTemplate;
import me.whereareiam.yui.common.style.config.PaletteTemplate;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.support.StaticListableBeanFactory;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Yui's texts and embeds as a running plugin has them: Yui's and the plugin's messages through Semantica, the default
 * style and palette, and the plugin's own embeds; for tests that read what a message says. The server's language is
 * English, and a person the test puts into {@link #getPeople() people} reads their own.
 */
@Getter
public final class PluginTexts implements AutoCloseable {
	private final InMemoryFluctlightService people = new InMemoryFluctlightService(DiscordLocale.ENGLISH_US);
	private final Semantica semantica;
	private final TextService texts;
	private final ConfiguredEmbeds embeds;

	/**
	 * The texts of a plugin without embeds of its own.
	 *
	 * @param id     the plugin's id
	 * @param plugin the plugin's main class
	 */
	public PluginTexts(@NotNull String id, @NotNull Class<?> plugin) {
		this(id, plugin, Map::of);
	}

	/**
	 * @param id     the plugin's id
	 * @param plugin the plugin's class, beside whose resources its translations are
	 * @param own    the embeds it ships
	 */
	public PluginTexts(@NotNull String id, @NotNull Class<?> plugin, @NotNull EmbedDefaults own) {
		ConfigPath nothing = ConfigPath.of(Path.of("build", "no-messages"));
		Syntax syntax = new MessageConfiguration().syntax();
		List<DeclaredTexts> declared = List.of(new DeclaredTexts(TextService.class), new DeclaredTexts(MessageConfiguration.class));
		semantica = new MessageConfiguration().semantica(declared, syntax, nothing);
		new PluginTextLayers(semantica).add(id, plugin, nothing);
		String translations = id + "-translations";
		semantica.replace(translations, translations(plugin).stream()
				.map(folder -> Layer.owned(translations, FileSource.of(folder, MessageConfiguration.TEXTS), Layer.DEFAULTS))
				.toArray(Layer[]::new));

		texts = new SemanticaTextService(semantica, syntax, provider(FluctlightService.class, people),
				provider(Settings.class, new SettingsTemplate().supply(new Settings())));
		ObjectProvider<Palette> palette = provider(Palette.class, new PaletteTemplate().supply(new Palette()));
		EmbedCatalog catalog = new EmbedCatalog(provider(EmbedStyle.class, new EmbedsTemplate().supply(new EmbedStyle())));
		embeds = new ConfiguredEmbeds(catalog, new EmbedFilling(texts, palette), texts, palette);
		embeds.add(id, own.embeds(), List.of());
	}

	@Override
	public void close() {
		semantica.close();
	}

	// A plugin's jar holds its translations beside its classes, while a test has the two in folders of their own.
	private static List<Path> translations(Class<?> plugin) {
		try {
			return Collections.list(plugin.getClassLoader().getResources(ClasspathSource.FOLDER)).stream()
					.filter(folder -> folder.getProtocol().equals("file"))
					.map(folder -> Path.of(URI.create(folder.toString())))
					.toList();
		} catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}
	}

	private static <T> ObjectProvider<T> provider(Class<T> type, T bean) {
		StaticListableBeanFactory beans = new StaticListableBeanFactory();
		beans.addBean(type.getSimpleName(), bean);

		return beans.getBeanProvider(type);
	}
}
