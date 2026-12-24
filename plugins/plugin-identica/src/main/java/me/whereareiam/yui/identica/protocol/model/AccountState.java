package me.whereareiam.yui.identica.protocol.model;

import lombok.Builder;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * How a linked account stands, as its network tells the member it belongs to. Times are in Unix milliseconds.
 */
@Value
@Builder
@Jacksonized
public class AccountState {
	@NotNull String id;
	@NotNull String name;
	boolean online;
	/**
	 * Since when it is online; {@code null} while it is not.
	 */
	@Nullable Long since;
	/**
	 * When it was last seen; {@code null} when the network does not know.
	 */
	@Nullable Long lastSeen;
	/**
	 * Since when it is blocked; {@code null} while it is not.
	 */
	@Nullable Long blockedSince;
	/**
	 * Whether each login waits for the member's answer.
	 */
	boolean confirmation;
	/**
	 * Whether the network lets the member turn that on.
	 */
	boolean confirmationAvailable;
	/**
	 * Whether the member hears of new logins.
	 */
	boolean notices;
	/**
	 * Whether the network lets the member reset the password.
	 */
	boolean passwordReset;

	/**
	 * @return the account
	 */
	public @NotNull Account account() {
		return new Account(id, name);
	}
}
