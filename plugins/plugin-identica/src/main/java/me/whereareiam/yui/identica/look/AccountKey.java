package me.whereareiam.yui.identica.look;

import lombok.Value;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * The key of a button: what it does, with which account of which network. Whether the account is the member's who
 * presses it is Identica's to say.
 */
@Value
public class AccountKey {
	@NotNull AccountVerb verb;
	@NotNull String network;
	@NotNull String account;

	/**
	 * @return the key as a button carries it
	 */
	public @NotNull String write() {
		return verb.getId() + "." + network + "." + account;
	}

	/**
	 * @param key a button's key
	 * @return what it says, or empty when Yui wrote no such key
	 */
	public static @NotNull Optional<AccountKey> read(@Nullable String key) {
		String[] parts = key == null ? new String[0] : key.split("\\.", 3);
		if (parts.length < 3) return Optional.empty();

		return AccountVerb.of(parts[0]).map(verb -> new AccountKey(verb, parts[1], parts[2]));
	}
}
