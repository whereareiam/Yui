package me.whereareiam.yui.common.message;

import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.common.Semantica;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.model.config.settings.Settings;
import me.whereareiam.yui.api.service.FluctlightService;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.util.Locale;

/**
 * Resolves Yui's and plugins' messages through Semantica and renders them for Discord. A text is read in the locale
 * asked for, the reader's primary language, or the default locale of {@code settings.yml} when the user has no
 * fluctlight; Discord's unknown locale reads English.
 */
@Service
@RequiredArgsConstructor
public class SemanticaTextService implements TextService {
	private final @NotNull Semantica semantica;
	private final @NotNull ObjectProvider<FluctlightService> fluctlights;
	private final @NotNull ObjectProvider<Settings> settings;

	@Override
	public @NotNull String resolve(@NotNull Message message, @NotNull DiscordLocale locale) {
		Locale reader = locale == DiscordLocale.UNKNOWN ? MessageConfiguration.ENGLISH : Locale.forLanguageTag(locale.getLocale());
		return DiscordRenderer.render(semantica.resolve(message, reader));
	}

	@Override
	public @NotNull String resolve(@NotNull Message message, @NotNull Fluctlight reader) {
		return resolve(message, reader.getPrimaryLanguage());
	}

	@Override
	public @NotNull String resolve(@NotNull Message message, long user) {
		return fluctlights.getObject().get(user).map(reader -> resolve(message, reader)).orElseGet(() -> resolve(message));
	}

	@Override
	public @NotNull String resolve(@NotNull Message message) {
		return resolve(message, settings.getObject().getLocale());
	}

	@Override
	public boolean has(@NotNull Message message) {
		return semantica.has(message.getKey());
	}
}
