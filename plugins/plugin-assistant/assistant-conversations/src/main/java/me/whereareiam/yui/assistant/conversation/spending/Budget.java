package me.whereareiam.yui.assistant.conversation.spending;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.assistant.conversation.spending.exception.TokensSpentException;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * The tokens a run spends, the most it may spend, and the requests that failed. Once the most is reached, no further
 * request is sent; those already on their way are still counted, so a run ends at most a few answers above it.
 */
@RequiredArgsConstructor
public final class Budget {
	private final long most;
	private final Map<String, Long> spent = new TreeMap<>();
	private final List<String> failures = new ArrayList<>();
	private long total;

	/**
	 * Counts tokens.
	 *
	 * @param what   what they were for, such as a model's input
	 * @param tokens the tokens
	 */
	public synchronized void spend(@NotNull String what, long tokens) {
		if (tokens == 0) return;

		spent.merge(what, tokens, Long::sum);
		total += tokens;
	}

	/**
	 * Notes a request that failed: the plugin goes on without its answer, but a run must not pass on that.
	 *
	 * @param failure why it failed
	 */
	public synchronized void fail(@NotNull RuntimeException failure) {
		failures.add(failure.getClass().getSimpleName() + ": " + failure.getMessage());
	}

	/**
	 * Whether the most was reached.
	 *
	 * @return whether it was
	 */
	public synchronized boolean isSpent() {
		return total >= most;
	}

	/**
	 * Why requests failed.
	 *
	 * @return the reasons, one for each request
	 */
	public synchronized @NotNull List<String> failures() {
		return List.copyOf(failures);
	}

	/**
	 * Refuses a request once the most was reached.
	 *
	 * @throws TokensSpentException when it was
	 */
	public void check() {
		if (isSpent()) throw new TokensSpentException(most);
	}

	@Override
	public synchronized String toString() {
		return total + " of at most " + most + " tokens " + spent;
	}
}
