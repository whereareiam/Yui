package me.whereareiam.yui.common.language;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.language.GeneratedLanguageMessages;
import me.whereareiam.yui.api.language.LanguageMessages;
import me.whereareiam.yui.api.language.LanguageNames;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.model.config.languages.Language;
import me.whereareiam.yui.api.model.config.languages.Languages;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Yui's {@link LanguageNames}: a language's text of {@code languages.yml}'s texts in the reader's language, else
 * Discord's name for it, else its locale; and the emoji of {@code languages.yml}, as it stands after the last reload,
 * when Discord takes it.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DefaultLanguageNames implements LanguageNames {
	private static final LanguageMessages NAMES = new GeneratedLanguageMessages();

	private final @NotNull ObjectProvider<Languages> languages;
	private final @NotNull TextService texts;

	@Override
	public @NotNull String name(@NotNull DiscordLocale language, @NotNull Fluctlight reader) {
		Message name = NAMES.language(language.getLocale()).name();
		if (texts.has(name)) return texts.resolve(name, reader);

		String discords = language.getNativeName();

		return discords.isBlank() ? language.getLocale() : discords;
	}

	@Override
	public @NotNull Optional<Emoji> emoji(@NotNull DiscordLocale language) {
		String emoji = languages.getObject().get(language).map(Language::getEmoji).orElse(null);
		if (emoji == null || emoji.isBlank()) return Optional.empty();

		try {
			return Optional.of(Emoji.fromFormatted(emoji));
		} catch (IllegalArgumentException invalid) {
			log.warn("[Languages] The emoji of {} in languages.yml is not one Discord takes, so its name is shown: {}",
					language.getLocale(), emoji);
			return Optional.empty();
		}
	}
}
