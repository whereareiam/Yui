package me.whereareiam.yui.identica.connection.network;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.scheduler.Scheduler;
import me.whereareiam.yui.identica.connection.model.Arrival;
import me.whereareiam.yui.identica.protocol.exchange.NetworkRequest;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * One network's instances and what is on its way to them. Held requests are answered outside its lock.
 */
@RequiredArgsConstructor
class Network {
	// An instance repeats a message until it hears that Yui took it, which is a matter of seconds.
	private static final Duration REMEMBERED = Duration.ofHours(1);

	@Getter
	private final @NotNull String name;
	/**
	 * Where its messages are handled, one after the other.
	 */
	@Getter
	private final @NotNull Scheduler lane;
	private final @NotNull Clock clock;

	private final @NotNull Map<String, Instance> instances = new LinkedHashMap<>();
	private final @NotNull Map<String, Instant> taken = new HashMap<>();

	/**
	 * Takes note of an instance's request and what it took of Yui's messages. A new start of an instance replaces the
	 * one before, whose messages are dropped.
	 *
	 * @param request the request
	 * @return what its coming means
	 */
	@NotNull Arrival arrive(@NotNull NetworkRequest request) {
		Runnable replaced = () -> {
		};
		boolean first;
		String gone = null;
		synchronized (this) {
			Instant now = clock.instant();
			instances.values().removeIf(instance -> !instance.isOnline(now) && !instance.hasMessages());
			first = online().isEmpty();

			Instance instance = instances.get(request.getInstance());
			if (instance == null || !instance.getRun().equals(request.getRun())) {
				if (instance != null) {
					gone = instance.getRun();
					replaced = instance.release(now);
				}
				instance = new Instance(request.getInstance(), request.getRun());
				instances.put(instance.getName(), instance);
			}
			instance.took(request.getReceived());
			instance.seen(now);
		}
		replaced.run();

		return new Arrival(first, gone);
	}

	/**
	 * @param message the id of a message an instance sent
	 * @return whether Yui had not taken it before
	 */
	synchronized boolean takes(@NotNull String message) {
		Instant now = clock.instant();
		taken.values().removeIf(at -> at.isBefore(now.minus(REMEMBERED)));

		return taken.putIfAbsent(message, now) == null;
	}

	/**
	 * Holds an instance's request until there is a message for it, which may be at once.
	 *
	 * @param request the instance's request
	 * @return completes with the messages
	 */
	@NotNull CompletableFuture<List<String>> hold(@NotNull NetworkRequest request) {
		Runnable before;
		CompletableFuture<List<String>> held;
		synchronized (this) {
			Instance instance = instances.get(request.getInstance());
			if (instance == null || !instance.getRun().equals(request.getRun())) return CompletableFuture.completedFuture(List.of());

			before = instance.release(clock.instant());
			if (instance.hasMessages()) held = CompletableFuture.completedFuture(instance.waiting());
			else held = instance.hold();
		}
		before.run();

		return held;
	}

	/**
	 * Lets go of a request that was held long enough, unless it was answered.
	 *
	 * @param held what {@link #hold} returned
	 */
	void release(@NotNull CompletableFuture<List<String>> held) {
		List<Runnable> answers = new ArrayList<>();
		synchronized (this) {
			for (Instance instance : instances.values())
				if (instance.holds(held)) answers.add(instance.release(clock.instant()));
		}
		answers.forEach(Runnable::run);
	}

	/**
	 * Lets go of every request, since Yui stops.
	 */
	void releaseAll() {
		List<Runnable> answers;
		synchronized (this) {
			answers = instances.values().stream().map(instance -> instance.release(clock.instant())).toList();
		}
		answers.forEach(Runnable::run);
	}

	/**
	 * @return the names of the instances that are online, the one heard of first at the front
	 */
	synchronized @NotNull List<String> online() {
		Instant now = clock.instant();

		return instances.values().stream().filter(instance -> instance.isOnline(now)).map(Instance::getName).toList();
	}

	/**
	 * @param instance the name of an instance that is online
	 * @param id       the message's id
	 * @param message  the message
	 * @return the instance's start it goes to, or null when the instance is gone
	 */
	@Nullable String send(@NotNull String instance, @NotNull String id, @NotNull String message) {
		Runnable answer;
		String run;
		synchronized (this) {
			Instance receiver = instances.get(instance);
			if (receiver == null || !receiver.isOnline(clock.instant())) return null;

			receiver.send(id, message);
			run = receiver.getRun();
			answer = receiver.release(clock.instant());
		}
		answer.run();

		return run;
	}

	/**
	 * Takes back a message no instance needs any more.
	 *
	 * @param id the message's id
	 */
	synchronized void withdraw(@NotNull String id) {
		instances.values().forEach(instance -> instance.took(List.of(id)));
	}
}
