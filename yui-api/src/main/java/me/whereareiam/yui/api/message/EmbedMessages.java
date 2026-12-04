package me.whereareiam.yui.api.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;

/**
 * {@code messages/<locale>/embeds.yml}: the author and footer of each kind of embed, in Yui's default locale; an
 * empty text leaves it out.
 */
@Messages("embeds")
public interface EmbedMessages {
	Primary primary();

	Kind secondary();

	Kind success();

	Kind warning();

	Kind error();

	Kind info();

	interface Primary {
		@Default("")
		Message author();

		@Default("Yui")
		Message footer();
	}

	interface Kind {
		@Default("")
		Message author();

		@Default("")
		Message footer();
	}
}
