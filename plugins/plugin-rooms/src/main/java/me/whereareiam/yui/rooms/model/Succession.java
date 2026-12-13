package me.whereareiam.yui.rooms.model;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Value;
import org.jetbrains.annotations.NotNull;

/**
 * What happens to a room whose owner left while others stay.
 */
@Value
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class Succession {
	@NotNull Kind kind;

	/**
	 * Who the room passes to, by user id, for {@link Kind#PASS}; 0 otherwise.
	 */
	long heir;

	public static @NotNull Succession keep() {
		return new Succession(Kind.KEEP, 0);
	}

	public static @NotNull Succession passTo(long heir) {
		return new Succession(Kind.PASS, heir);
	}

	public static @NotNull Succession close() {
		return new Succession(Kind.CLOSE, 0);
	}

	public static @NotNull Succession ask() {
		return new Succession(Kind.ASK, 0);
	}

	/**
	 * What happens to the room.
	 */
	public enum Kind {
		/**
		 * It stays the owner's.
		 */
		KEEP,
		/**
		 * It passes to {@link #getHeir()}.
		 */
		PASS,
		/**
		 * It is closed for everyone.
		 */
		CLOSE,
		/**
		 * The owner is asked.
		 */
		ASK
	}
}
