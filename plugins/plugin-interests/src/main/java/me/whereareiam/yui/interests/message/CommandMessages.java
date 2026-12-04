package me.whereareiam.yui.interests.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;

/**
 * {@code messages/<locale>/commands.yml}: the texts of {@code /topics}.
 */
@Messages("interests.commands")
public interface CommandMessages {
	Topics topics();

	interface Topics {
		@Default("Change the topics you are here for")
		Message description();

		@Default("/topics")
		Message example();

		Menu menu();

		Saved saved();
	}

	interface Menu {
		@Default("Your topics")
		Message title();

		@Default("Pick the topics you are here for; each one opens its channels to you.")
		Message description();
	}

	interface Saved {
		@Default("Topics saved")
		Message title();

		@Default("Your channels follow your topics now.")
		Message description();
	}
}
