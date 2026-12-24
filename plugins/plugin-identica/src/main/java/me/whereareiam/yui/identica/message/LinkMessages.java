package me.whereareiam.yui.identica.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;
import org.jetbrains.annotations.NotNull;

/**
 * {@code link} of {@code messages/<locale>.yml}: the message that tells how to link, the form for the code and what
 * came of it.
 */
@Messages("identica.link")
public interface LinkMessages {
	@NotNull Invitation invitation();

	@NotNull Form form();

	@NotNull Result result();

	@NotNull Problem problem();

	/**
	 * The message in the channel, and what Links asks a member with.
	 */
	interface Invitation {
		@Default("Link your Minecraft account")
		@NotNull Message title();

		@Default("""
				1. Join the server and type `/link`.
				2. Press **Link account** here and enter the code.
				3. Confirm your Discord name in the game.""")
		@NotNull Message description();
	}

	/**
	 * The form for the code.
	 */
	interface Form {
		@Default("Link your Minecraft account")
		@NotNull Message title();

		@Default("The code you got in the game")
		@NotNull Message code();
	}

	/**
	 * How far the link is, in the reply to the form.
	 */
	interface Result {
		@Default("**Confirm it in the game**: the server asks **{account}** whether this Discord account is yours.")
		@NotNull Message confirmInGame(@NotNull String account);

		@Default("**{account}** is linked to your Discord account now.")
		@NotNull Message linked(@NotNull String account);

		@Default("**{account}** was not linked: it was declined in the game.")
		@NotNull Message declined(@NotNull String account);
	}

	/**
	 * Why the code was not taken.
	 */
	interface Problem {
		@Default("This code is unknown or too old. Type `/link` in the game to get a new one.")
		@NotNull Message unknownCode();

		@Default("Too many tries. Wait a while and try again.")
		@NotNull Message tooManyTries();

		@Default("This Minecraft account is linked to another Discord account.")
		@NotNull Message alreadyLinked();

		@Default("Your Discord account has as many Minecraft accounts as it may have.")
		@NotNull Message tooManyAccounts();
	}
}
