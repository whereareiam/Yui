package me.whereareiam.yui.identica.protocol;

import com.fasterxml.jackson.annotation.JsonCreator;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;

/**
 * How a {@link BotRequest} ended: as the network says, or that it said nothing.
 */
public enum ResultStatus {
	OK,
	/**
	 * The player finishes it in the game.
	 */
	ASK_IN_GAME,
	UNKNOWN_CODE,
	TOO_MANY_TRIES,
	/**
	 * The account is another member's.
	 */
	ALREADY_LINKED,
	/**
	 * The member has as many accounts as the network allows.
	 */
	TOO_MANY_ACCOUNTS,
	/**
	 * The account is not the member's.
	 */
	NOT_LINKED,
	/**
	 * Logins are confirmed for the account, which has to be turned off first, in the game.
	 */
	CONFIRMATION_ON,
	NOT_ONLINE,
	/**
	 * The network does not offer it for the account.
	 */
	NOT_AVAILABLE,
	/**
	 * The question was answered, or ended, before.
	 */
	NOT_WAITING,
	UNKNOWN_ACTION,
	FAILED,
	/**
	 * No instance of the network was connected to ask.
	 */
	OFFLINE,
	/**
	 * An instance was asked and did not answer in time, so the action may have happened.
	 */
	NO_ANSWER;

	/**
	 * @param name the status as the network writes it
	 * @return the status; {@link #FAILED} for one this version of Yui does not know
	 */
	@JsonCreator
	public static @NotNull ResultStatus of(@Nullable String name) {
		return Arrays.stream(values())
				.filter(status -> status != OFFLINE && status != NO_ANSWER && status.name().equals(name))
				.findFirst()
				.orElse(FAILED);
	}
}
