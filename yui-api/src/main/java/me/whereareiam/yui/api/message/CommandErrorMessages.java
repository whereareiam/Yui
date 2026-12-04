package me.whereareiam.yui.api.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;
import me.whereareiam.semantica.declaration.Segment;

/**
 * {@code messages/<locale>/commands.yml}, {@code error}: what a member reads when a command cannot run.
 */
@Messages("commands.error")
public interface CommandErrorMessages {
	@Default("An unexpected error occurred. Please try again later.")
	Message exception();

	NotFound command();

	Syntax syntax();

	Argument argument();

	Permission permission();

	Sender sender();

	Unexpected unexpected();

	Requirement requirement();

	Cooldown cooldown();

	Validation validation();

	interface NotFound {
		@Default("Command not found")
		Message title();

		@Default("The command you tried to use does not exist. Please check the command name and try again.")
		Message description();
	}

	interface Syntax {
		@Default("Invalid syntax")
		Message title();

		@Default("The command syntax is incorrect.")
		Message description();

		@Default("Correct usage")
		Message correctUsage();
	}

	interface Argument {
		@Default("Invalid argument")
		Message title();

		@Default("One of the arguments you provided could not be parsed.")
		Message description();

		@Default("Error details")
		Message errorDetails();
	}

	interface Permission {
		@Default("Permission denied")
		Message title();

		@Default("You do not have permission to use this command.")
		Message description();

		@Default("Required permission")
		Message requiredPermission();
	}

	interface Sender {
		@Default("Invalid command sender")
		Message title();

		@Default("This command cannot be used in this context.")
		Message description();
	}

	interface Unexpected {
		@Default("Unexpected error")
		Message title();

		@Default({"An unexpected error occurred while processing your command:", "```", "{value}", "```"})
		Message description(String value);
	}

	interface Requirement {
		@Default("Seems like you don't have the rights")
		Message title();

		@Default("Unfortunately, you do not meet the requirements to use this command.")
		Message description();

		/**
		 * Why a condition failed, by its reason's key, such as {@code owns.missing}; written by whoever defines the
		 * condition.
		 */
		Message reasons(@Segment String key);
	}

	interface Cooldown {
		@Default("Not so fast")
		Message title();

		@Default("You can use this command again in {seconds, plural, one {# second} other {# seconds}}.")
		Message description(long seconds);
	}

	interface Validation {
		@Default("You cannot use this command on yourself!")
		Message sameUser();

		@Default("User parameter is required!")
		Message userRequired();

		@Default("Invalid button configuration!")
		Message invalidButton();
	}
}
