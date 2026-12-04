package me.whereareiam.yui.adapter.command.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import org.jetbrains.annotations.NotNull;

/**
 * {@code commands.help}: the categories and the commands in each.
 */
public interface HelpMessages {
	@Default("Shows all commands organized by categories with their descriptions and usage examples.")
	@NotNull Message description();

	@Default("/yui help UTILITY")
	@NotNull Message example();

	@NotNull Variables variables();

	@NotNull Information information();

	/**
	 * What each category is for, beside its name in {@code words.category}.
	 */
	@NotNull Categories category();

	interface Variables {
		@Default("Displays the list of commands in the specified category.")
		@NotNull Message category();
	}

	interface Information {
		@NotNull Global global();

		@NotNull Specific specific();
	}

	interface Global {
		@Default("Help Information")
		@NotNull Message title();

		@Default("Select a category to see the commands in it.")
		@NotNull Message description();
	}

	interface Specific {
		@Default("Help Information")
		@NotNull Message title(@NotNull String categoryName);

		@Default("List of commands in the \"{categoryName}\" category.")
		@NotNull Message description(@NotNull String categoryName);

		@Default("Command: {commandName}")
		@NotNull Message headFormat(@NotNull String commandName);

		@Default({"Example: `{example}`", "*Description: {description}*"})
		@NotNull Message footFormat(@NotNull Message example, @NotNull Message description);
	}

	interface Categories {
		@Default("Tools and commands for general use and information")
		@NotNull Message utility();

		@Default("Entertainment commands to have a good time")
		@NotNull Message fun();

		@Default("Commands to maintain order and manage users")
		@NotNull Message moderation();

		@Default("Advanced settings and server management commands")
		@NotNull Message administration();
	}
}
