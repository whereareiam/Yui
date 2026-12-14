package me.whereareiam.yui.feeds.route;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.whereareiam.conditia.DeferredPlace;
import me.whereareiam.yui.feeds.model.RouteSettings;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A route of {@code routes/} ready to route: its channel and the role it mentions found, and its {@code when} bound.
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
	/**
	 * The role its posts mention, by id; null when they mention nobody.
	 */
	private final @Nullable Long mention;
	private final @NotNull DeferredPlace when;
}
