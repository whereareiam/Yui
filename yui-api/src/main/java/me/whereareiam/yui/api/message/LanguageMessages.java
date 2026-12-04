package me.whereareiam.yui.api.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Messages;
import me.whereareiam.semantica.declaration.Segment;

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
	Language language(@Segment String locale);

	interface Language {
		Message name();
	}
}
