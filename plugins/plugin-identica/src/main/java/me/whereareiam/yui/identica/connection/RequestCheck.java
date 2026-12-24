package me.whereareiam.yui.identica.connection;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.web.WebhookRequest;
import me.whereareiam.yui.identica.config.IdenticaSettings;
import me.whereareiam.yui.identica.config.NetworkSettings;
import me.whereareiam.yui.identica.connection.exception.UntrustedRequestException;
import me.whereareiam.yui.identica.protocol.signature.Direction;
import me.whereareiam.yui.identica.protocol.signature.NetworkSignature;
import me.whereareiam.yui.identica.protocol.signature.Stamp;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/**
 * Tells whether a request is from a network of {@code settings.yml}, before anything of its body is read: its network
 * is known, its signature is made with the network's key, it is not old and did not come before, as far back as Yui can know.
 */
@Component
@RequiredArgsConstructor
class RequestCheck {
	private static final Duration MOST_SKEW = Duration.ofMinutes(5);
	private static final int LONGEST_NONCE = 64;

	private final @NotNull ObjectProvider<IdenticaSettings> settings;
	private final @NotNull SeenNonces seen;
	private final @NotNull Clock clock;

	/**
	 * @param request a request as it came
	 * @return what its headers say, now known to be true
	 * @throws UntrustedRequestException when it is not to be trusted
	 */
	@NotNull Stamp check(@NotNull WebhookRequest request) {
		String network = request.header(Headers.NETWORK).orElseThrow(() -> new UntrustedRequestException("it names no network"));
		byte[] key = settings.getObject().network(network)
				.filter(NetworkSettings::hasKey)
				.map(NetworkSettings::getKey)
				.orElseThrow(() -> new UntrustedRequestException("settings.yml has no network of its name with a key"));

		Stamp stamp = new Stamp(network, time(request, network), nonce(request, network));
		String expected = NetworkSignature.sign(key, Direction.REQUEST, stamp, request.getBody());
		if (!NetworkSignature.matches(expected, request.header(Headers.SIGNATURE).orElse(null)))
			throw refused(network, "its signature is not made with the network's key");

		Instant signed = Instant.ofEpochMilli(stamp.getTime());
		if (Duration.between(signed, clock.instant()).abs().compareTo(MOST_SKEW) > 0)
			throw refused(network, "it was signed more than " + MOST_SKEW.toMinutes() + " minutes from now, so one of the clocks is wrong");
		if (!seen.knows(signed)) throw refused(network, "it was signed before Yui started, so it may have come before");
		if (!seen.add(network, stamp.getNonce())) throw refused(network, "it came before");

		return stamp;
	}

	private static long time(WebhookRequest request, String network) {
		try {
			return Long.parseLong(request.header(Headers.TIME).orElse(""));
		} catch (NumberFormatException malformed) {
			throw refused(network, "it does not say when it was signed");
		}
	}

	private static String nonce(WebhookRequest request, String network) {
		return request.header(Headers.NONCE)
				.filter(nonce -> !nonce.isBlank() && nonce.length() <= LONGEST_NONCE)
				.orElseThrow(() -> refused(network, "it has no nonce"));
	}

	private static UntrustedRequestException refused(String network, String reason) {
		return new UntrustedRequestException("as " + network + ": " + reason);
	}
}
