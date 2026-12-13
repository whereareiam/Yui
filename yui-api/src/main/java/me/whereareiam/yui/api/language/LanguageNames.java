package me.whereareiam.yui.api.language;

import me.whereareiam.yui.api.model.Fluctlight;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/**
 * How Yui shows a language to a member: by the emoji {@code languages.yml} gives it, or by its name in the reader's
 * language. The name is the language's text of {@code messages/<locale>/languages.yml} ({@link LanguageMessages});
 * without one, Discord's own name for the language; without that, its locale. An emoji Discord does not take counts
 * as none, so the name is shown instead.
 *
 * <pre>{@code
 * String label = names.emoji(language).map(Emoji::getFormatted).orElseGet(() -> names.name(language, member));
 * }</pre>
 */
public interface LanguageNames {
	/**
	 * @param language the language
	 * @param reader   whose language the name is in
	 * @return the language's name, never blank
	 */
	@NotNull String name(@NotNull DiscordLocale language, @NotNull Fluctlight reader);

	/**
	 * The language's name in the server's language, for what everyone reads alike, such as a panel in a channel.
	 *
	 * @param language the language
	 * @return the language's name, never blank
	 */
	@NotNull String name(@NotNull DiscordLocale language);

	/**
	 * @param language the language
	 * @return the emoji {@code languages.yml} gives it, or empty when it gives none or one Discord does not take
	 */
	@NotNull Optional<Emoji> emoji(@NotNull DiscordLocale language);
}
