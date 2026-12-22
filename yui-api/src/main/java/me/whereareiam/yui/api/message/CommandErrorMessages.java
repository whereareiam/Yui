package me.whereareiam.yui.api.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;
import me.whereareiam.semantica.declaration.Segment;
import org.jetbrains.annotations.NotNull;

/**
 * {@code messages/<locale>/commands.yml}, {@code error}: what a member reads when a command cannot run.
 */
@Messages("commands.error")
public interface CommandErrorMessages {
	@Default("An unexpected error occurred. Please try again later.")
	@NotNull Message exception();

	@NotNull NotFound command();

	@NotNull Syntax syntax();

	@NotNull Argument argument();

	@NotNull Permission permission();

	@NotNull Sender sender();

	@NotNull Unexpected unexpected();

	@NotNull Requirement requirement();

	@NotNull Cooldown cooldown();

	@NotNull Validation validation();

	interface NotFound {
		@Default("Command not found")
		@NotNull Message title();

		@Default("The command you tried to use does not exist. Please check the command name and try again.")
		@NotNull Message description();
	}

	interface Syntax {
		@Default("Invalid syntax")
		@NotNull Message title();

		@Default("The command syntax is incorrect.")
		@NotNull Message description();

		@Default("Correct usage")
		@NotNull Message correctUsage();
	}

	interface Argument {
		@Default("Invalid argument")
		@NotNull Message title();

		@Default("One of the arguments you provided could not be parsed.")
		@NotNull Message description();

		@Default("Error details")
		@NotNull Message errorDetails();
	}

	interface Permission {
		@Default("Permission denied")
		@NotNull Message title();

		@Default("You do not have permission to use this command.")
		@NotNull Message description();

		@Default("Required permission")
		@NotNull Message requiredPermission();
	}

	interface Sender {
		@Default("Invalid command sender")
		@NotNull Message title();

		@Default("This command cannot be used in this context.")
		@NotNull Message description();
	}

	interface Unexpected {
		@Default("Unexpected error")
		@NotNull Message title();

		@Default({"An unexpected error occurred while processing your command:", "```", "{value}", "```"})
		@NotNull Message description(@NotNull String value);
	}

	interface Requirement {
		@Default("Seems like you don't have the rights")
		@NotNull Message title();

		@Default("Unfortunately, you do not meet the requirements to use this command.")
		@NotNull Message description();

		/**
		 * Why one of Yui's own conditions failed, by its reason's key, such as {@code owns.missing}. A plugin's
		 * condition has its reasons in the plugin's texts, {@code <plugin>.conditions.<condition>.<reason>}.
		 */
		@NotNull Message reasons(@Segment @NotNull String key);
	}

	interface Cooldown {
		@Default("Not so fast")
		@NotNull Message title();

		@Default("You can use this command again in {seconds, plural, one {# second} other {# seconds}}.")
		@NotNull Message description(long seconds);
	}

	interface Validation {
		@Default("You cannot use this command on yourself!")
		@NotNull Message sameUser();

		@Default("User parameter is required!")
		@NotNull Message userRequired();

		@Default("Invalid button configuration!")
		@NotNull Message invalidButton();
	}
}
