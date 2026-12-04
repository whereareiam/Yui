package me.whereareiam.yui.api.model.type;

import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Represents a duration of time that can be parsed from human-readable strings.
 * <p>
 * Supports the following formats:
 * <ul>
 *   <li>Seconds: {@code 30s}, {@code 600s}</li>
 *   <li>Minutes: {@code 5m}, {@code 30m}</li>
 *   <li>Hours: {@code 2h}, {@code 24h}</li>
 *   <li>Days: {@code 1d}, {@code 7d}</li>
 *   <li>Weeks: {@code 1w}, {@code 2w}</li>
 *   <li>Combined: {@code 1h30m}, {@code 2d12h}, {@code 1w3d}</li>
 * </ul>
 * <p>
 * Examples:
 * <pre>{@code
 * Duration.parse("5m");         // 5 minutes
 * Duration.parse("1h30m");      // 1 hour and 30 minutes
 * Duration.parse("2d");         // 2 days
 * Duration.parse("1w3d12h");    // 1 week, 3 days, and 12 hours
 * }</pre>
 */
@Getter
@EqualsAndHashCode
@SuppressWarnings("unused")
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public class Duration {
	private static final Pattern PATTERN = Pattern.compile("(\\d+)([smhdw])");

	private final long seconds;

	/**
	 * Parses a duration string into a Duration object.
	 *
	 * @param input The duration string (e.g., "5m", "1h30m", "2d")
	 * @return A Duration object representing the parsed time
	 * @throws IllegalArgumentException if the input format is invalid
	 */
	public static @NotNull Duration parse(@Nullable String input) {
		if (input == null || input.isBlank()) throw new IllegalArgumentException("Duration string cannot be null or empty");

		String normalized = input.trim().toLowerCase();
		Matcher matcher = PATTERN.matcher(normalized);

		long totalSeconds = 0;
		boolean matched = false;

		while (matcher.find()) {
			matched = true;
			long value = Long.parseLong(matcher.group(1));
			totalSeconds += value * Unit.of(matcher.group(2).charAt(0)).seconds;
		}

		if (!matched)
			throw new IllegalArgumentException("Invalid duration format: " + input + ". Expected format like '5m', '1h30m', '2d'");

		return new Duration(totalSeconds);
	}

	/**
	 * Creates a Duration from seconds.
	 *
	 * @param seconds The number of seconds
	 * @return A Duration object
	 */
	public static @NotNull Duration ofSeconds(long seconds) {
		return new Duration(seconds);
	}

	/**
	 * Creates a Duration from minutes.
	 *
	 * @param minutes The number of minutes
	 * @return A Duration object
	 */
	public static @NotNull Duration ofMinutes(long minutes) {
		return new Duration(minutes * Unit.MINUTE.seconds);
	}

	/**
	 * Creates a Duration from hours.
	 *
	 * @param hours The number of hours
	 * @return A Duration object
	 */
	public static @NotNull Duration ofHours(long hours) {
		return new Duration(hours * Unit.HOUR.seconds);
	}

	/**
	 * Creates a Duration from days.
	 *
	 * @param days The number of days
	 * @return A Duration object
	 */
	public static @NotNull Duration ofDays(long days) {
		return new Duration(days * Unit.DAY.seconds);
	}

	/**
	 * Gets the duration in minutes.
	 *
	 * @return The duration in minutes
	 */
	public long toMinutes() {
		return seconds / Unit.MINUTE.seconds;
	}

	/**
	 * Gets the duration in hours.
	 *
	 * @return The duration in hours
	 */
	public long toHours() {
		return seconds / Unit.HOUR.seconds;
	}

	/**
	 * Gets the duration in days.
	 *
	 * @return The duration in days
	 */
	public long toDays() {
		return seconds / Unit.DAY.seconds;
	}

	/**
	 * Converts to a TimeUnit-compatible value.
	 *
	 * @param unit The target TimeUnit
	 * @return The duration in the specified unit
	 */
	public long to(@NotNull TimeUnit unit) {
		return unit.convert(seconds, TimeUnit.SECONDS);
	}

	/**
	 * Returns a human-readable string representation.
	 * <p>
	 * Always returns the most compact representation (e.g., "5m" instead of "300s").
	 *
	 * @return A string representation (e.g., "5m", "1h30m", "2d")
	 */
	@Override
	public String toString() {
		if (seconds == 0) return "0s";

		long remaining = seconds;
		StringBuilder sb = new StringBuilder();
		for (Unit unit : Unit.values()) {
			long amount = remaining / unit.seconds;
			if (amount <= 0) continue;

			sb.append(amount).append(unit.letter);
			remaining %= unit.seconds;
		}

		if (sb.isEmpty()) sb.append(remaining).append(Unit.SECOND.letter);

		return sb.toString();
	}

	/**
	 * The units a duration is written in, largest first, each with the letter it is written with.
	 */
	@RequiredArgsConstructor
	private enum Unit {
		WEEK('w', 604800),
		DAY('d', 86400),
		HOUR('h', 3600),
		MINUTE('m', 60),
		SECOND('s', 1);

		private final char letter;
		private final long seconds;

		private static @NotNull Unit of(char letter) {
			return Arrays.stream(values())
					.filter(unit -> unit.letter == letter)
					.findFirst()
					.orElseThrow(() -> new IllegalArgumentException("Unknown time unit: " + letter));
		}
	}
}
