package me.whereareiam.yui.interests.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;

/**
 * {@code messages/<locale>/commands.yml}: the texts of {@code /interests}.
 */
@Messages("interests.commands")
public interface CommandMessages {
	Interests interests();

	/**
	 * {@code /interests}.
	 */
	interface Interests {
		@Default("Change what you are here for")
		Message description();

		@Default("/interests")
		Message example();

		Overview overview();
	}

	/**
	 * What {@code /interests} shows first: the member's picks in each group shown to them.
	 */
	interface Overview {
		@Default("Your interests")
		Message title();

		@Default("What you picked in each group. Pick a group below to change it.")
		Message description();

		@Default("Nothing yet")
		Message none();

		@Default("Change a group…")
		Message change();
	}
}
