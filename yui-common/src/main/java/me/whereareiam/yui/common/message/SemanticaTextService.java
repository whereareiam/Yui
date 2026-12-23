package me.whereareiam.yui.common.message;

import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Content;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.Value;
import me.whereareiam.semantica.common.Semantica;
import me.whereareiam.semantica.syntax.Syntax;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.model.config.Settings;
import me.whereareiam.yui.api.service.FluctlightService;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Resolves Yui's and plugins' messages through Semantica and renders them for Discord. A text is read in the locale
 * asked for, the reader's primary language, or the default locale of {@code settings.yml} when the user has no
 * fluctlight; Discord's unknown locale reads English.
 */
@Service
@RequiredArgsConstructor
public class SemanticaTextService implements TextService {
	private final @NotNull Semantica semantica;
	private final @NotNull Syntax syntax;
	private final @NotNull ObjectProvider<FluctlightService> fluctlights;
	private final @NotNull ObjectProvider<Settings> settings;

	@Override
	public @NotNull String resolve(@NotNull Message message, @NotNull DiscordLocale locale) {
		return DiscordRenderer.render(semantica.resolve(message, locale(locale)));
	}

	@Override
	public @NotNull String resolve(@NotNull Message message, @NotNull Fluctlight reader) {
		return resolve(message, reader.getPrimaryLanguage());
	}

	@Override
	public @NotNull String resolve(@NotNull Message message, long user) {
		return resolve(message, language(user));
	}

	@Override
	public @NotNull String resolve(@NotNull Message message) {
		return resolve(message, settings.getObject().getLocale());
	}

	@Override
	public @NotNull String resolve(@NotNull Content content, @NotNull Map<String, ? extends Value> values) {
		return resolve(content, values, settings.getObject().getLocale());
	}

	@Override
	public @NotNull String resolve(@NotNull Content content, @NotNull Map<String, ? extends Value> values, @NotNull DiscordLocale locale) {
		return DiscordRenderer.render(semantica.resolve(content, values, List.of(locale(locale))));
	}

	@Override
	public @NotNull String plain(@NotNull Content content, @NotNull Map<String, ? extends Value> values) {
		return plain(content, values, settings.getObject().getLocale());
	}

	@Override
	public @NotNull String plain(@NotNull Content content, @NotNull Map<String, ? extends Value> values, @NotNull DiscordLocale locale) {
		return semantica.resolve(content, values, List.of(locale(locale))).plain();
	}

	@Override
	public @NotNull DiscordLocale language(long user) {
		return fluctlights.getObject().get(user).map(Fluctlight::getPrimaryLanguage).orElseGet(() -> settings.getObject().getLocale());
	}

	@Override
	public @NotNull List<String> faults(@NotNull Content content, @NotNull Predicate<String> known) {
		List<String> faults = new ArrayList<>();
		semantica.check(content).forEach(issue -> faults.add(issue.getDetail()));
		if (!faults.isEmpty()) return faults;

		syntax.parse(content.getSource()).arguments().stream()
				.filter(name -> !known.test(name))
				.forEach(name -> faults.add("{" + name + "} is a value nothing gives"));

		return faults;
	}

	private static Locale locale(DiscordLocale locale) {
		return locale == DiscordLocale.UNKNOWN ? MessageConfiguration.ENGLISH : Locale.forLanguageTag(locale.getLocale());
	}

	@Override
	public boolean has(@NotNull Message message) {
		return semantica.has(message.getKey());
	}
}
