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
final class InteractionPaths {
	/** What stands between a component's path and what makes its id unique. */
	static final char UNIQUE_SEPARATOR = '|';

	static @NotNull String qualify(@Nullable String path) {
		if (path != null && path.indexOf(':') >= 0) return path;

		return Constants.PREFIX + ":" + path;
	}

	/** A component id of its own for the path, for a component that carries a payload or attributes. */
	static @NotNull String unique(@NotNull String path) {
		return qualify(path) + UNIQUE_SEPARATOR + UUID.randomUUID();
	}

	/** The path a component id was made for, without what makes it unique. */
	static @NotNull String pathOf(@NotNull String componentId) {
		int separator = componentId.indexOf(UNIQUE_SEPARATOR);

		return separator < 0 ? componentId : componentId.substring(0, separator);
	}
}
