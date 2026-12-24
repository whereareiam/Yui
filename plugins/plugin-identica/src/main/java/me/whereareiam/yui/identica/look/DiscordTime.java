package me.whereareiam.yui.identica.look;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.NotNull;

import java.time.Duration;
import java.time.Instant;

/**
 * Writes times the way Discord shows them, in each reader's own time zone.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class DiscordTime {
	/**
	 * @param millis a time in Unix milliseconds
	 * @return the time of day, with the date when it is not today's
	 */
	public static @NotNull String at(long millis, @NotNull Instant now) {
		boolean recent = Duration.between(Instant.ofEpochMilli(millis), now).abs().compareTo(Duration.ofHours(18)) < 0;

		return "<t:" + millis / 1000 + (recent ? ":t>" : ":f>");
	}

	/**
	 * @param millis a time in Unix milliseconds
	 * @return how long ago it is
	 */
	public static @NotNull String ago(long millis) {
		return "<t:" + millis / 1000 + ":R>";
	}
}
