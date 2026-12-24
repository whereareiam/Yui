package me.whereareiam.yui.identica.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;
import org.jetbrains.annotations.NotNull;

/**
 * {@code account} of {@code messages/<locale>.yml}: a member's account and what they can do with it.
 */
@Messages("identica.account")
public interface AccountMessages {
	@NotNull Overview overview();

	@NotNull None none();

	@NotNull Choice choice();

	@NotNull Button button();

	@NotNull Password password();

	@NotNull Blocked blocked();

	@NotNull Unblocked unblocked();

	@NotNull Result result();

	@NotNull Problem problem();

	/**
	 * The account: one sentence on how it stands, then one on how its logins are handled.
	 */
	interface Overview {
		@NotNull Status status();

		@NotNull Logins logins();
	}

	interface Status {
		@Default("**Online** since {since}.")
		@NotNull Message online(@NotNull String since);

		@Default("**Offline**{seen, select, none {} other {, last seen {seen}}}.")
		@NotNull Message offline(@NotNull String seen);

		@Default("**Blocked** since {since}. Nobody can log in until you unblock it.")
		@NotNull Message blocked(@NotNull String since);
	}

	interface Logins {
		@Default("Each login **waits for your Yes** in Discord.")
		@NotNull Message confirmed();

		@Default("Logins are **not confirmed** in Discord. You get a notice for each new login.")
		@NotNull Message noticed();

		@Default("Logins are **not confirmed** in Discord, and you get no notices of them.")
		@NotNull Message silent();
	}

	/**
	 * What a member without an account sees.
	 */
	interface None {
		@Default("No account linked yet")
		@NotNull Message title();

		@Default("Join the server, type `/link` and enter the code you get there.")
		@NotNull Message description();

		@Default("Enter the code")
		@NotNull Message button();
	}

	/**
	 * The menu of a member with several accounts.
	 */
	interface Choice {
		@Default("Which account?")
		@NotNull Message title();

		@Default("Several Minecraft accounts are linked to your Discord account.")
		@NotNull Message description();

		@Default("Pick an account")
		@NotNull Message placeholder();
	}

	/**
	 * The buttons below an account.
	 */
	interface Button {
		@Default("Kick")
		@NotNull Message kick();

		@Default("Block")
		@NotNull Message block();

		/**
		 * In place of {@link #block()} where no account stands above the button.
		 */
		@Default("Block the account")
		@NotNull Message blockAccount();

		@Default("Unblock")
		@NotNull Message unblock();

		@Default("Unlink")
		@NotNull Message unlink();

		@Default("Reset password")
		@NotNull Message resetPassword();

		@NotNull Confirmation confirmation();

		@NotNull Notices notices();
	}

	interface Confirmation {
		@Default("Confirm logins: turn on")
		@NotNull Message turnOn();

		@Default("Confirm logins: turn off")
		@NotNull Message turnOff();
	}

	interface Notices {
		@Default("Login notices: turn on")
		@NotNull Message turnOn();

		@Default("Login notices: turn off")
		@NotNull Message turnOff();
	}

	/**
	 * The code that resets the password, in a reply only the member sees.
	 */
	interface Password {
		@Default("Choose a new password")
		@NotNull Message title();

		@Default("Join as **{account}** and type the command below when the server asks for your password, or while you are logged in. "
				+ "The code is valid until {until}. "
				+ "Show it to nobody: our team never asks for it.")
		@NotNull Message description(@NotNull String account, @NotNull String until);

		@Default("Code")
		@NotNull Message code();

		@Default("`/resetpassword <code> <new password>`")
		@NotNull Message command();

		/**
		 * In place of {@link #command()} while logins are confirmed.
		 */
		@Default("`/resetpassword <code> <new password> <recovery code>`\n"
				+ "One of your recovery codes is needed too, since your logins are confirmed in Discord.")
		@NotNull Message commandWithRecovery();
	}

	/**
	 * The account was blocked from a direct message.
	 */
	interface Blocked {
		@Default("Account blocked")
		@NotNull Message title();

		@Default("**{account}** was kicked and nobody can log in now. Choose a new password, then unblock it.")
		@NotNull Message description(@NotNull String account);
	}

	/**
	 * The account was unblocked from a direct message.
	 */
	interface Unblocked {
		@Default("Account unblocked")
		@NotNull Message title();

		@Default("**{account}** can log in again.")
		@NotNull Message description(@NotNull String account);
	}

	interface Result {
		@Default("Kicked.")
		@NotNull Message kicked();

		@Default("Finish it in the game: the server asks the account there.")
		@NotNull Message finishInGame();
	}

	/**
	 * Why something was not done with the account.
	 */
	interface Problem {
		@Default("This Minecraft account is not linked to your Discord account.")
		@NotNull Message notLinked();

		@Default("The account is not online.")
		@NotNull Message notOnline();

		@Default("Join the server with this account first: you finish this in the game.")
		@NotNull Message joinFirst();

		@Default("Login confirmation is on for this account. Turn it off first, which you finish in the game, then unlink it.")
		@NotNull Message confirmationOn();

		@Default("The server does not offer this for your account.")
		@NotNull Message notAvailable();

		@Default("Yui cannot send you a direct message, and that is where it would ask you. "
				+ "Allow direct messages from members of this Discord server, then try again.")
		@NotNull Message unreachable();
	}
}
