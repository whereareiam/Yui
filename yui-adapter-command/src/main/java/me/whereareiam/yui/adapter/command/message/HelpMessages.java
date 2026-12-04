package me.whereareiam.yui.adapter.command.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;

/**
 * {@code commands.help}: the categories and the commands in each.
 */
public interface HelpMessages {
	@Default("Shows all commands organized by categories with their descriptions and usage examples.")
	Message description();

	@Default("/yui help UTILITY")
	Message example();

	Variables variables();

	Information information();

	/**
	 * What each category is for, beside its name in {@code words.category}.
	 */
	Categories category();

	interface Variables {
		@Default("Displays the list of commands in the specified category.")
		Message category();
	}

	interface Information {
		Global global();

		Specific specific();
	}

	interface Global {
		@Default("Help Information")
		Message title();

		@Default("Select a category to see the commands in it.")
		Message description();
	}

	interface Specific {
		@Default("Help Information")
		Message title(String categoryName);

		@Default("List of commands in the \"{categoryName}\" category.")
		Message description(String categoryName);

		@Default("Command: {commandName}")
		Message headFormat(String commandName);

		@Default({"Example: `{example}`", "*Description: {description}*"})
		Message footFormat(Message example, Message description);
	}

	interface Categories {
		@Default("Tools and commands for general use and information")
		Message utility();

		@Default("Entertainment commands to have a good time")
		Message fun();

		@Default("Commands to maintain order and manage users")
		Message moderation();

		@Default("Advanced settings and server management commands")
		Message administration();
	}
}
