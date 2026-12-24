package me.whereareiam.yui.identica.connection;

import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;

/**
 * The nonces of the last ten minutes, twice as long as a request's time may be off, so a request cannot be sent again.
 * They are held in memory, so a request signed before this began may have come unseen; see {@link #knows}.
 */
@Component
class SeenNonces {
	private static final Duration KEPT = Duration.ofMinutes(10);

	private final @NotNull Clock clock;
	private final @NotNull Instant since;
	private final @NotNull Map<String, Instant> seen = new HashMap<>();

	SeenNonces(@NotNull Clock clock) {
		this.clock = clock;
		this.since = clock.instant().truncatedTo(ChronoUnit.MILLIS);
	}

	/**
	 * @param signed when a request was signed
	 * @return whether its nonce would be here, had it come before
	 */
	boolean knows(@NotNull Instant signed) {
		return !signed.isBefore(since);
	}

	/**
	 * @param network the network of a request whose signature was checked
	 * @param nonce   its nonce
	 * @return whether it is the first with that nonce
	 */
	synchronized boolean add(@NotNull String network, @NotNull String nonce) {
		Instant now = clock.instant();
		seen.values().removeIf(at -> at.isBefore(now.minus(KEPT)));

		return seen.putIfAbsent(network + " " + nonce, now) == null;
	}
}
