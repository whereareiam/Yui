package me.whereareiam.yui.assistant.conversation.spending;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.assistant.conversation.spending.exception.TokensSpentException;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

/**
 * The tokens one run may spend, and what it spent them on.
 *
 * <p>What a request costs is known only once it was answered, and several conversations are played at once. So a request
 * is let through only when there is room for it beside those still running, each counted as the largest its model has
 * had; one without room waits until a running one ended, and is refused when none is left to wait for. A model's first
 * request is waited for before its second. A run therefore goes past the most only by what its last request is larger
 * than any before.
 */
@RequiredArgsConstructor
public final class Budget {
	private final long most;
	private final Lock lock = new ReentrantLock();
	private final Condition ended = lock.newCondition();
	private final Map<String, Long> spent = new TreeMap<>();
	private final Map<String, Long> largest = new HashMap<>();
	private final List<Request> running = new ArrayList<>();
	private final List<String> failures = new ArrayList<>();
	private boolean refused;

	/**
	 * Starts a request, once there is room for it.
	 *
	 * @param model the model it asks
	 * @return the request, closed when it was answered or failed
	 * @throws TokensSpentException when no room is left
	 */
	public @NotNull Request request(@NotNull String model) {
		lock.lock();
		try {
			while (!refused && !fits(model) && !running.isEmpty()) ended.awaitUninterruptibly();
			if (refused || !fits(model)) {
				refused = true;
				throw new TokensSpentException(most);
			}

			Request request = new Request(model);
			running.add(request);

			return request;
		} finally {
			lock.unlock();
		}
	}

	// A model that was not answered yet has no size to count with, so its first request runs alone among its own.
	private boolean fits(String model) {
		long total = total();
		if (total >= most) return false;
		if (!largest.containsKey(model)) return running.stream().noneMatch(request -> request.model.equals(model));

		long expected = running.stream().mapToLong(request -> largest.getOrDefault(request.model, 0L)).sum();

		return total + expected + largest.get(model) <= most;
	}

	private long total() {
		return spent.values().stream().mapToLong(Long::longValue).sum();
	}

	/**
	 * Whether the run is over: the most was reached, or a request found no room.
	 *
	 * @return whether it is
	 */
	public boolean isSpent() {
		lock.lock();
		try {
			return refused || total() >= most;
		} finally {
			lock.unlock();
		}
	}

	/**
	 * Why requests failed.
	 *
	 * @return the reasons, one for each request
	 */
	public @NotNull List<String> failures() {
		lock.lock();
		try {
			return List.copyOf(failures);
		} finally {
			lock.unlock();
		}
	}

	@Override
	public String toString() {
		lock.lock();
		try {
			return total() + " of at most " + most + " tokens " + spent;
		} finally {
			lock.unlock();
		}
	}

	/**
	 * One request to a model, from before it is sent until it was answered or failed.
	 */
	@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
	public final class Request implements AutoCloseable {
		private final String model;
		private long tokens;

		/**
		 * Counts tokens it took.
		 *
		 * @param kind   what they were, such as {@code input}
		 * @param tokens the tokens
		 */
		public void spend(@NotNull String kind, long tokens) {
			if (tokens == 0) return;

			lock.lock();
			try {
				spent.merge(model + " " + kind, tokens, Long::sum);
				this.tokens += tokens;
			} finally {
				lock.unlock();
			}
		}

		/**
		 * Notes that it failed: the plugin goes on without its answer, but a run must not pass on that.
		 *
		 * @param failure why it failed
		 */
		public void fail(@NotNull RuntimeException failure) {
			lock.lock();
			try {
				failures.add(failure.getClass().getSimpleName() + ": " + failure.getMessage());
			} finally {
				lock.unlock();
			}
		}

		@Override
		public void close() {
			lock.lock();
			try {
				running.remove(this);
				if (tokens > 0) largest.merge(model, tokens, Math::max);
				ended.signalAll();
			} finally {
				lock.unlock();
			}
		}
	}
}
