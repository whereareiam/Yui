package me.whereareiam.yui.api.message.embed;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;
import org.jetbrains.annotations.NotNull;

/**
 * {@code messages/<locale>/embeds.yml}: the author and footer of each kind of embed, in Yui's default locale; an
 * empty text leaves it out.
 */
@Messages("embeds")
public interface EmbedMessages {
	@NotNull Primary primary();

	@NotNull Kind secondary();

	@NotNull Kind success();

	@NotNull Kind warning();

	@NotNull Kind error();

	@NotNull Kind info();

	interface Primary {
		@Default("")
		@NotNull Message author();

		@Default("Yui")
		@NotNull Message footer();
	}

	interface Kind {
		@Default("")
		@NotNull Message author();

		@Default("")
		@NotNull Message footer();
	}
}
