package me.whereareiam.yui.adapter.command.factory;

import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.message.TextService;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * The descriptions of Discord commands and their options. A description is the key of a command's message, as
 * {@link me.whereareiam.yui.api.command.CommandTexts} names it ({@code commands.clear.description}), or plain text that
 * stays as written.
 */
@RequiredArgsConstructor
final class CommandDescriptions {
	private final @NotNull TextService texts;

	/**
	 * The description in Yui's default locale.
	 */
	@NotNull String text(@Nullable String description) {
		if (description == null || description.isBlank()) return "";

		Message message = Message.of(description);

		return texts.has(message) ? texts.resolve(message) : description;
	}

	/**
	 * The description in each Discord locale, when it is the key of a message; plain text has none.
	 */
	@NotNull Map<DiscordLocale, String> localizations(@Nullable String description) {
		Map<DiscordLocale, String> localizations = new HashMap<>();
		if (description == null || description.isBlank() || !texts.has(Message.of(description))) return localizations;

		for (DiscordLocale locale : DiscordLocale.values()) {
			if (locale == DiscordLocale.UNKNOWN) continue;

			String translated = texts.resolve(Message.of(description), locale);
			if (!translated.isBlank()) localizations.put(locale, translated);
		}

		return localizations;
	}
}
