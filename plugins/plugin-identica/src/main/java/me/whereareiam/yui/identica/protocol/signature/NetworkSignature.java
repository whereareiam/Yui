package me.whereareiam.yui.identica.protocol.signature;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Signs what goes between a network and Yui with the key both hold: the HMAC-SHA256 of the direction, the
 * {@link Stamp} and the body.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class NetworkSignature {
	private static final String ALGORITHM = "HmacSHA256";
	private static final String VERSION = "v1";

	/**
	 * @param key       the network's key
	 * @param direction which way the body goes
	 * @param stamp     what its headers say
	 * @param body      the body
	 * @return the signature, as its header carries it
	 */
	public static @NotNull String sign(byte @NotNull [] key, @NotNull Direction direction, @NotNull Stamp stamp, byte @NotNull [] body) {
		String time = Long.toString(stamp.getTime());
		String head = String.join("\n", VERSION, direction.getWire(), stamp.getNetwork(), time, stamp.getNonce(), "");
		try {
			Mac mac = Mac.getInstance(ALGORITHM);
			mac.init(new SecretKeySpec(key, ALGORITHM));
			mac.update(head.getBytes(StandardCharsets.UTF_8));

			return VERSION + "=" + HexFormat.of().formatHex(mac.doFinal(body));
		} catch (NoSuchAlgorithmException | InvalidKeyException impossible) {
			throw new IllegalStateException("Every Java runtime has " + ALGORITHM, impossible);
		}
	}

	/**
	 * Compares in constant time, so its time tells nothing of the key.
	 *
	 * @param expected the signature Yui makes
	 * @param given    the one that came, or null when none did
	 * @return whether they are the same
	 */
	public static boolean matches(@NotNull String expected, @Nullable String given) {
		if (given == null) return false;

		return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), given.getBytes(StandardCharsets.UTF_8));
	}
}
