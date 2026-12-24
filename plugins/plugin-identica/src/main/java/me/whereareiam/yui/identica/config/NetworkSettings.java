package me.whereareiam.yui.identica.config;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import me.whereareiam.yui.api.atlas.ref.ChannelRef;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Base64;

/**
 * One network of {@code settings.yml}: the key it shares with Yui, the channel that tells how to link, and
 * where the pictures of its players' heads come from.
 */
@Getter
public class NetworkSettings {
	private static final int LEAST_BYTES = 32;
	private static final String NONE = "none";
	private static final String HEAD = "https://mc-heads.net/avatar/{name}/96";

	/**
	 * The key's bytes; empty without one, when every request of the network is refused.
	 */
	private final byte @NotNull [] key;
	private final @Nullable ChannelRef channel;
	/**
	 * The address of a player's head, in which {@code {name}} and {@code {id}} stand for the account's; empty when
	 * the setting is {@code none}.
	 */
	private final @NotNull String head;

	/**
	 * @param key     the key as Identica has it, base64url without padding
	 * @param channel where the message with the steps is kept, or null for none
	 * @param head    where a player's head comes from, {@code none} for no picture, or null for the default
	 * @throws IllegalArgumentException when the key is not base64url, or shorter than 32 bytes; it is not repeated
	 */
	@JsonCreator
	public NetworkSettings(
			@JsonProperty("key") @Nullable String key,
			@JsonProperty("channel") @Nullable ChannelRef channel,
			@JsonProperty("head") @Nullable String head
	) {
		this.key = key == null || key.isBlank() ? new byte[0] : bytes(key.strip());
		this.channel = channel;
		this.head = head == null ? HEAD : NONE.equals(head) ? "" : head;
	}

	/**
	 * @return whether it has a key, without which it cannot connect
	 */
	public boolean hasKey() {
		return key.length > 0;
	}

	private static byte[] bytes(String key) {
		byte[] bytes;
		try {
			bytes = Base64.getUrlDecoder().decode(key);
		} catch (IllegalArgumentException malformed) {
			throw new IllegalArgumentException("The key is not written in base64url");
		}
		if (bytes.length < LEAST_BYTES) throw new IllegalArgumentException("The key is shorter than " + LEAST_BYTES + " bytes");

		return bytes;
	}
}
