package me.whereareiam.yui.identica.protocol;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

/**
 * What Yui asks of a network, and which of its instances have to hear it: an instance knows only the players connected
 * to it.
 */
@Getter
@RequiredArgsConstructor
public enum BotAction {
	LINK_REDEEM("link.redeem", Reach.ANY),
	ACCOUNT_SHOW("account.show", Reach.EVERY),
	ACCOUNT_KICK("account.kick", Reach.EVERY),
	ACCOUNT_BLOCK("account.block", Reach.EVERY),
	ACCOUNT_UNBLOCK("account.unblock", Reach.ANY),
	ACCOUNT_UNLINK("account.unlink", Reach.ANY),
	NOTICES_SET("notices.set", Reach.ANY),
	CONFIRMATION_SET("confirmation.set", Reach.EVERY),
	PASSWORD_RESET("password.reset", Reach.ANY),
	LOGIN_ANSWER("login.answer", Reach.ASKER),
	/**
	 * Has no result.
	 */
	LOGIN_UNDELIVERED("login.undelivered", Reach.ANY),
	LINKS_LIST("links.list", Reach.ANY);

	/**
	 * How it is written in a message.
	 */
	private final @NotNull String wire;
	private final @NotNull Reach reach;

	/**
	 * Which instances an action goes to.
	 */
	public enum Reach {
		/**
		 * One that is online.
		 */
		ANY,
		/**
		 * Each that is online, of whose answers the best counts.
		 */
		EVERY,
		/**
		 * The one whose question is answered.
		 */
		ASKER
	}
}
