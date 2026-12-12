package me.whereareiam.yui.common.authority.layout;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.Optional;

/**
 * A category or channel of {@code channels.yml} by its key, as Yui stores which Discord channel it made for it:
 * {@code category/socialismus}, {@code channel/s-help-ru}. A channel Yui replaced, because its type changed, is kept as
 * {@code retired/<id>} until it is deleted or let go.
 */
@Value
public class DeclaredKey {
	/**
	 * What the key names.
	 */
	@NotNull Kind kind;

	/**
	 * The key in the file, or the retired channel's id.
	 */
	@NotNull String name;

	public static @NotNull DeclaredKey category(@NotNull String name) {
		return new DeclaredKey(Kind.CATEGORY, name);
	}

	public static @NotNull DeclaredKey channel(@NotNull String name) {
		return new DeclaredKey(Kind.CHANNEL, name);
	}

	public static @NotNull DeclaredKey retired(long channel) {
		return new DeclaredKey(Kind.RETIRED, Long.toString(channel));
	}

	/**
	 * @param stored a key as {@link #stored()} writes it
	 * @return the key, empty for one Yui does not write
	 */
	public static @NotNull Optional<DeclaredKey> parse(@NotNull String stored) {
		int slash = stored.indexOf('/');
		if (slash < 0) return Optional.empty();

		String prefix = stored.substring(0, slash);

		return Arrays.stream(Kind.values())
				.filter(kind -> kind.getPrefix().equals(prefix))
				.findFirst()
				.map(kind -> new DeclaredKey(kind, stored.substring(slash + 1)));
	}

	/**
	 * @return the key as Yui stores it
	 */
	public @NotNull String stored() {
		return kind.getPrefix() + "/" + name;
	}

	/**
	 * What a key names, and the prefix it is stored with.
	 */
	@Getter
	@RequiredArgsConstructor
	public enum Kind {
		CATEGORY("category"),
		CHANNEL("channel"),
		RETIRED("retired");

		private final @NotNull String prefix;
	}
}
