package me.whereareiam.yui.common.service.interaction;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.yui.api.Constants;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * The paths of Yui's components: a path without an owner is Yui's own and gets Yui's prefix, a plugin's arrives
 * qualified with its id through its own {@code InteractionService}.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class InteractionPaths {
	/** What stands between a component's path and what makes its id unique. */
	static final char UNIQUE_SEPARATOR = '|';

	/** What stands between a keyed component's path and its key. */
	static final char KEY_SEPARATOR = '#';

	static @NotNull String qualify(@Nullable String path) {
		if (path != null && path.indexOf(':') >= 0) return path;

		return Constants.PREFIX + ":" + path;
	}

	/** A component id of its own for the path, for a component that carries a payload or attributes. */
	static @NotNull String unique(@NotNull String path) {
		return qualify(path) + UNIQUE_SEPARATOR + UUID.randomUUID();
	}

	/** The id of a component of the path that carries the key. */
	static @NotNull String keyed(@NotNull String path, @NotNull String key) {
		if (key.indexOf(UNIQUE_SEPARATOR) >= 0 || key.indexOf(KEY_SEPARATOR) >= 0)
			throw new IllegalArgumentException("A component's key holds neither | nor #: " + key);

		return qualify(path) + KEY_SEPARATOR + key;
	}

	/** The path a component id was made for, without what makes it unique or its key. */
	static @NotNull String pathOf(@NotNull String componentId) {
		int separator = separator(componentId);

		return separator < 0 ? componentId : componentId.substring(0, separator);
	}

	/** The key a component id carries, or null when it carries none. */
	public static @Nullable String keyOf(@NotNull String componentId) {
		int separator = componentId.indexOf(KEY_SEPARATOR);

		return separator < 0 ? null : componentId.substring(separator + 1);
	}

	private static int separator(String componentId) {
		int unique = componentId.indexOf(UNIQUE_SEPARATOR);
		int key = componentId.indexOf(KEY_SEPARATOR);
		if (unique < 0) return key;
		if (key < 0) return unique;

		return Math.min(unique, key);
	}
}
