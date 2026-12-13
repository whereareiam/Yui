package me.whereareiam.yui.feeds.route;

import lombok.RequiredArgsConstructor;
import me.whereareiam.conditia.Conditions;
import me.whereareiam.conditia.DeferredPlace;
import me.whereareiam.conditia.exception.ConditionException;
import me.whereareiam.yui.api.Reloadable;
import me.whereareiam.yui.api.atlas.Atlas;
import me.whereareiam.yui.api.config.ConfigId;
import me.whereareiam.yui.feeds.condition.FeedParts;
import me.whereareiam.yui.feeds.model.FeedSettings;
import me.whereareiam.yui.feeds.model.RouteSettings;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

/**
 * The routes of {@code settings.yml}, in its order, bound as the plugin starts and again on {@code /yui reload}: each
 * channel found through Atlas and each {@code when} bound to the event. A route that names a channel or a condition
 * that does not exist stops the start or the reload with its path.
 */
@Component
@RequiredArgsConstructor
public class Routes implements Reloadable {
	private final AtomicReference<List<Route>> bound = new AtomicReference<>(List.of());
	private final AtomicReference<Boolean> running = new AtomicReference<>(false);

	private final @NotNull ObjectProvider<FeedSettings> settings;
	private final @NotNull Conditions conditions;
	private final @NotNull Atlas atlas;

	/**
	 * Binds the routes, once the plugin's conditions are there.
	 */
	public void start() {
		running.set(true);
		bind();
	}

	/**
	 * Lets the routes' conditions go.
	 */
	public void stop() {
		running.set(false);
		close(bound.getAndSet(List.of()));
	}

	@Override
	public void reload() {
		if (running.get()) bind();
	}

	/**
	 * @return the routes, in the order of {@code settings.yml}
	 */
	public @NotNull List<Route> all() {
		return bound.get();
	}

	/**
	 * @param name a route's name
	 * @return the route
	 */
	public @NotNull Optional<Route> find(@NotNull String name) {
		return all().stream().filter(route -> route.getName().equals(name)).findFirst();
	}

	private void bind() {
		List<Route> routes = new ArrayList<>();
		try {
			for (Map.Entry<ConfigId, RouteSettings> entry : settings.getObject().getRoutes().entrySet())
				routes.add(bind(entry.getKey().toString(), entry.getValue()));
		} catch (IllegalArgumentException | ConditionException refused) {
			close(routes);
			throw refused;
		}

		close(bound.getAndSet(List.copyOf(routes)));
	}

	private Route bind(String name, RouteSettings route) {
		long channel = atlas.id(route.getChannel());
		DeferredPlace when = conditions.deferredPlace("routes." + name + ".when", route.getWhen(), FeedParts.EVENT);

		return new Route(name, route, channel, when);
	}

	private static void close(List<Route> routes) {
		routes.forEach(route -> route.getWhen().close());
	}
}
