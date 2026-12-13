package me.whereareiam.yui.api.limit;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import org.jetbrains.annotations.NotNull;

import java.time.Duration;

/**
 * How much a subject may take of a bucket: {@code amount} in a window of {@code window}, which starts with the first
 * take. A take counts one use, or an amount the caller names, such as the tokens of an answer; a cooldown is one use
 * a window. Buckets are named like texts, a plugin's with its id: {@code command:hello},
 * {@code conversation:onboarding}, {@code assistant:tokens}.
 *
 * <pre>{@code
 * Limit.cooldown("command:" + group, Duration.ofSeconds(30));
 * Limit.quota("assistant:questions", 20, Duration.ofDays(1)).stored();
 * Limit.quota("assistant:tokens", 200_000, Duration.ofDays(1)).stored();
 * }</pre>
 */
@Getter
@ToString
@EqualsAndHashCode
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public final class Limit {
	/**
	 * The longest name of a bucket, as the database keeps it.
	 */
	public static final int BUCKET_LENGTH = 128;

	private final @NotNull String bucket;
	private final long amount;
	private final @NotNull Duration window;
	private final boolean stored;

	/**
	 * @param bucket what is limited
	 * @param wait   how long after a use the next may come
	 * @return one use a window, kept in memory
	 */
	public static @NotNull Limit cooldown(@NotNull String bucket, @NotNull Duration wait) {
		return quota(bucket, 1, wait);
	}

	/**
	 * @param bucket what is limited
	 * @param amount how much a window allows, in uses or in what the takes count, at least one
	 * @param window how long a window lasts from its first take, longer than zero
	 * @return the limit, kept in memory
	 * @throws IllegalArgumentException when the bucket is blank or too long, or the amount or the window are not
	 *                                  positive
	 */
	public static @NotNull Limit quota(@NotNull String bucket, long amount, @NotNull Duration window) {
		if (bucket.isBlank() || bucket.length() > BUCKET_LENGTH)
			throw new IllegalArgumentException("A bucket is 1 to " + BUCKET_LENGTH + " characters: " + bucket);
		if (amount < 1) throw new IllegalArgumentException("A limit allows an amount of at least one, not " + amount);
		if (!window.isPositive()) throw new IllegalArgumentException("A window lasts longer than zero, not " + window);

		return new Limit(bucket, amount, window, false);
	}

	/**
	 * @return this limit, remembered over a restart
	 */
	public @NotNull Limit stored() {
		return new Limit(bucket, amount, window, true);
	}
}
