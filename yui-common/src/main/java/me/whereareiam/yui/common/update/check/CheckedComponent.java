package me.whereareiam.yui.common.update.check;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

/**
 * What the updater checks: Yui itself or one plugin, by the id its events carry, the name its log lines show and the
 * version that runs.
 */
@Getter
@RequiredArgsConstructor
public final class CheckedComponent {
	/** The id the update events carry, {@code yui} or {@code plugin_<id>}. */
	private final @NotNull String id;

	/** The name the log shows. */
	private final @NotNull String name;

	/** The version that runs, as its build wrote it. */
	private final @NotNull String version;
}
