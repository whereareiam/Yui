package me.whereareiam.yui.feeds.source;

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
 * The signature GitHub and Forgejo send with a webhook: the HMAC-SHA256 of its body under the webhook's secret, in
 * hexadecimal. It is compared in constant time, so its time tells nothing of the secret.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class WebhookSignature {
	private static final String ALGORITHM = "HmacSHA256";

	/**
	 * @param secret    the webhook's secret
	 * @param body      the body as it was sent
	 * @param signature the hexadecimal signature the service sent, or null when it sent none
	 * @return whether the signature is the body's under the secret
	 */
	public static boolean matches(@NotNull String secret, byte @NotNull [] body, @Nullable String signature) {
		if (signature == null || secret.isEmpty()) return false;

		byte[] expected = sign(secret, body).getBytes(StandardCharsets.US_ASCII);

		return MessageDigest.isEqual(expected, signature.toLowerCase().getBytes(StandardCharsets.US_ASCII));
	}

	/**
	 * @param secret a secret
	 * @param body   a body
	 * @return the body's signature under the secret, as the service sends it: its HMAC-SHA256 in lower-case hexadecimal
	 */
	public static @NotNull String sign(@NotNull String secret, byte @NotNull [] body) {
		try {
			Mac mac = Mac.getInstance(ALGORITHM);
			mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), ALGORITHM));

			return HexFormat.of().formatHex(mac.doFinal(body));
		} catch (NoSuchAlgorithmException | InvalidKeyException impossible) {
			throw new IllegalStateException("Every Java runtime has " + ALGORITHM, impossible);
		}
	}
}
