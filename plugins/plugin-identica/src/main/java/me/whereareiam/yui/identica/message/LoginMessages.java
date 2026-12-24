package me.whereareiam.yui.identica.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;
import org.jetbrains.annotations.NotNull;

/**
 * {@code login} of {@code messages/<locale>.yml}: the direct messages about logins.
 */
@Messages("identica.login")
public interface LoginMessages {
	/**
	 * The first direct message, before login confirmation is turned on.
	 */
	@Default("Here Yui asks you whether a login is yours. Login confirmation is not on before you finish it in the game.")
	@NotNull Message introduction();

	@NotNull Question question();

	@NotNull Result result();

	@NotNull Notice notice();

	/**
	 * Whether a login is the member's.
	 */
	interface Question {
		@Default("Is this you?")
		@NotNull Message title();

		@Default("""
				Someone is logging in as **{account}** with your password.

				Press Yes only if you are joining right now. Our team never asks you to.""")
		@NotNull Message description(@NotNull String account);

		@NotNull Field field();

		@NotNull Answer answer();
	}

	/**
	 * What a login's message shows beside its text.
	 */
	interface Field {
		@Default("Address")
		@NotNull Message address();

		@Default("Server")
		@NotNull Message server();

		@Default("Asked")
		@NotNull Message asked();

		/**
		 * When it was asked, below {@link #asked()}.
		 */
		@Default("{asked}, for {minutes, plural, one {# minute} other {# minutes}}")
		@NotNull Message time(@NotNull String asked, int minutes);
	}

	/**
	 * The buttons of the question.
	 */
	interface Answer {
		@Default("Yes, let me in")
		@NotNull Message yes();

		@Default("No, refuse")
		@NotNull Message no();
	}

	/**
	 * What became of the question.
	 */
	interface Result {
		@NotNull Confirmed confirmed();

		@NotNull Refused refused();

		@NotNull Elsewhere elsewhere();

		@NotNull Expired expired();
	}

	interface Confirmed {
		@Default("Login confirmed")
		@NotNull Message title();

		@Default("**{account}** logged in at {at}.")
		@NotNull Message description(@NotNull String account, @NotNull String at);
	}

	interface Refused {
		@Default("Login refused")
		@NotNull Message title();

		@Default("Whoever tried this knows the password of **{account}**. Choose a new one.")
		@NotNull Message description(@NotNull String account);
	}

	/**
	 * The question was answered in the game.
	 */
	interface Elsewhere {
		@Default("Answered in the game")
		@NotNull Message title();

		@Default("This login needs no answer here any more.")
		@NotNull Message description();
	}

	interface Expired {
		@Default("No longer waiting")
		@NotNull Message title();

		@Default("This login ended without an answer. Join again to get a new question.")
		@NotNull Message description();
	}

	/**
	 * A login that needed no answer.
	 */
	interface Notice {
		@NotNull NewAddress newAddress();

		@NotNull KnownAddress knownAddress();

		@Default("That wasn't me")
		@NotNull Message notMe();
	}

	interface NewAddress {
		@Default("Login from a new address")
		@NotNull Message title();

		@Default("**{account}** logged in from an address you have not used before.")
		@NotNull Message description(@NotNull String account);

		@Default("Time")
		@NotNull Message time();
	}

	interface KnownAddress {
		@Default("**{account}** logged in on {network} from **{address}**.")
		@NotNull Message description(@NotNull String account, @NotNull String network, @NotNull String address);
	}
}
