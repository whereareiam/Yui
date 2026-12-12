package me.whereareiam.yui.api.language;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Messages;
import me.whereareiam.semantica.declaration.Segment;
import org.jetbrains.annotations.NotNull;

/**
 * {@code messages/<locale>/languages.yml}: the name of each language {@code languages.yml} offers, by its locale.
 * Without one, Discord's own name for the language is shown.
 *
 * <pre>{@code
 * de:
 *   name: "Deutsch"
 * }</pre>
 */
@Messages("languages")
public interface LanguageMessages {
	@NotNull Language language(@Segment @NotNull String locale);

	interface Language {
		@NotNull Message name();
	}
}
