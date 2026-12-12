package me.whereareiam.yui.api.limit;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import org.jetbrains.annotations.NotNull;

import java.time.Duration;

/**
 * How often a subject may use a bucket: {@code uses} times in a window of {@code window}, which starts with the first
 * use; a cooldown is one use a window. Buckets are named like texts, a plugin's with its id:
 * {@code command:hello}, {@code conversation:onboarding}, {@code assistant:questions}.
 *
 * <pre>{@code
 * Limit.cooldown("command:" + group, Duration.ofSeconds(30));
 * Limit.quota("assistant:questions", 20, Duration.ofDays(1)).stored();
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
	private final int uses;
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
	 * @param uses   how many uses a window allows, at least one
	 * @param window how long a window lasts from its first use, longer than zero
	 * @return the limit, kept in memory
	 * @throws IllegalArgumentException when the bucket is blank or too long, or the uses or the window are not positive
	 */
	public static @NotNull Limit quota(@NotNull String bucket, int uses, @NotNull Duration window) {
		if (bucket.isBlank() || bucket.length() > BUCKET_LENGTH)
			throw new IllegalArgumentException("A bucket is 1 to " + BUCKET_LENGTH + " characters: " + bucket);
		if (uses < 1) throw new IllegalArgumentException("A limit allows at least one use, not " + uses);
		if (!window.isPositive()) throw new IllegalArgumentException("A window lasts longer than zero, not " + window);

		return new Limit(bucket, uses, window, false);
	}

	/**
	 * @return this limit, remembered over a restart
	 */
	public @NotNull Limit stored() {
		return new Limit(bucket, uses, window, true);
	}
}
