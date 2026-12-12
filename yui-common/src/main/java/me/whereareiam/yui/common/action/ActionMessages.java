package me.whereareiam.yui.common.action;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;
import org.jetbrains.annotations.NotNull;

/**
 * {@code messages/<locale>/actions.yml}: what a member reads when a button's action does not run. The labels of Yui's
 * own actions are in the same file, {@code <name>.label}.
 */
@Messages("actions")
public interface ActionMessages {
	@NotNull Problem problem();

	@NotNull Translate translate();

	interface Problem {
		@Default("You do not meet what this button asks.")
		@NotNull Message denied();

		@Default("This button does nothing right now: what it sets off is not available.")
		@NotNull Message unavailable();

		@Default("Something went wrong. Please try again later.")
		@NotNull Message failed();
	}

	/**
	 * Yui's own action {@code translate}, which shows a panel's texts to a member in their language.
	 */
	interface Translate {
		@Default("Read in my language")
		@NotNull Message label();
	}
}
