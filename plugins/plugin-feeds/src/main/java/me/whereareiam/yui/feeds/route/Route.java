package me.whereareiam.yui.feeds.route;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.whereareiam.conditia.DeferredPlace;
import me.whereareiam.yui.feeds.model.RouteSettings;
import org.jetbrains.annotations.NotNull;

/**
 * A route of {@code settings.yml} ready to route: its channel found and its {@code when} bound.
 */
@Getter
@RequiredArgsConstructor
public final class Route {
	private final @NotNull String name;
	private final @NotNull RouteSettings settings;
	/**
	 * The channel it posts to, by id.
	 */
	private final long channel;
	private final @NotNull DeferredPlace when;
}
