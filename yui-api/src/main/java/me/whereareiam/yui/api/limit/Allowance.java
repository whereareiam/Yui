package me.whereareiam.yui.api.limit;

import lombok.EqualsAndHashCode;
import lombok.ToString;
import lombok.Value;
import org.jetbrains.annotations.NotNull;

import java.time.Duration;
import java.time.Instant;

/**
 * What {@link Limits} answers: a take is allowed, or the subject waits until a moment.
 */
public sealed interface Allowance {
	/**
	 * @return whether a take is allowed
	 */
	default boolean allowed() {
		return this instanceof Allowed;
	}

	/**
	 * A take is allowed; {@link Limits#take} counted it.
	 */
	@ToString
	@EqualsAndHashCode
	final class Allowed implements Allowance {
	}

	/**
	 * Nothing is left until the window ends.
	 */
	@Value
	class Waiting implements Allowance {
		/**
		 * When the window ends and takes are allowed again.
		 */
		@NotNull Instant until;

		/**
		 * @param now the moment it is
		 * @return how long is left, in whole seconds, at least one
		 */
		public long secondsLeft(@NotNull Instant now) {
			return Math.max(1, Duration.between(now, until).toSeconds() + 1);
		}
	}
}
