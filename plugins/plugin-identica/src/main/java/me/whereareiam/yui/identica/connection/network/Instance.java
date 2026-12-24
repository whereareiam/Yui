package me.whereareiam.yui.identica.connection.network;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * One start of one instance of a network: the messages it has not taken yet and the request it waits with. Its
 * {@link Network} guards it.
 */
@RequiredArgsConstructor
class Instance {
	private static final Duration GRACE = Duration.ofSeconds(15);
	// Yui's messages are a few hundred bytes each, so this many stay far below what a body may hold.
	private static final int MOST_AT_ONCE = 50;

	@Getter
	private final @NotNull String name;
	@Getter
	private final @NotNull String run;

	private final @NotNull Map<String, String> outbox = new LinkedHashMap<>();
	private @Nullable CompletableFuture<List<String>> held;
	private @NotNull Instant lastEnded = Instant.EPOCH;

	/**
	 * @param now the time
	 * @return whether it waits with a request, or did a moment ago
	 */
	boolean isOnline(@NotNull Instant now) {
		return held != null || Duration.between(lastEnded, now).compareTo(GRACE) < 0;
	}

	void seen(@NotNull Instant now) {
		lastEnded = now;
	}

	void send(@NotNull String id, @NotNull String message) {
		outbox.put(id, message);
	}

	void took(@NotNull Collection<String> ids) {
		ids.forEach(outbox::remove);
	}

	/**
	 * Holds a request, in place of the one held before. Whoever holds it has to {@link #release} it.
	 *
	 * @return completes with the messages for the instance
	 */
	@NotNull CompletableFuture<List<String>> hold() {
		held = new CompletableFuture<>();

		return held;
	}

	/**
	 * Ends holding, so that the request can be answered with what waits for the instance now.
	 *
	 * @param now the time
	 * @return what answers it, to be run once the network is no longer guarded
	 */
	@NotNull Runnable release(@NotNull Instant now) {
		CompletableFuture<List<String>> ended = held;
		if (ended == null) return () -> { };

		held = null;
		lastEnded = now;
		List<String> messages = waiting();

		return () -> ended.complete(messages);
	}

	/**
	 * @param request a request that was held
	 * @return whether it still is
	 */
	boolean holds(@NotNull CompletableFuture<List<String>> request) {
		return held == request;
	}

	boolean hasMessages() {
		return !outbox.isEmpty();
	}

	/**
	 * @return the messages it has not taken, oldest first; they stay until it says it took them
	 */
	@NotNull List<String> waiting() {
		return new ArrayList<>(outbox.values().stream().limit(MOST_AT_ONCE).toList());
	}
}
