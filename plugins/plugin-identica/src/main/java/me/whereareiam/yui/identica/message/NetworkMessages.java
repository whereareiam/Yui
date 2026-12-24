package me.whereareiam.yui.identica.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;
import org.jetbrains.annotations.NotNull;

/**
 * {@code network} of {@code messages/<locale>.yml}: why nothing came of asking a network.
 */
@Messages("identica.network")
public interface NetworkMessages {
	@NotNull Problem problem();

	interface Problem {
		@Default("**{network}** is not connected to Discord right now. Try again in a moment.")
		@NotNull Message offline(@NotNull String network);

		@Default("**{network}** did not answer in time, so it may or may not have happened. Look at your account before you try again.")
		@NotNull Message noAnswer(@NotNull String network);

		@Default("Something went wrong on the server. Try again, and tell the team if it stays so.")
		@NotNull Message failed();

		/**
		 * The button names a network that is not in the settings any more.
		 */
		@Default("This button belongs to a network that is no longer here.")
		@NotNull Message unknown();

		@Default("This server has several networks, and this button does not say which: {networks}.")
		@NotNull Message whichOne(@NotNull String networks);
	}
}
