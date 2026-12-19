package me.whereareiam.yui.feeds.route;

import lombok.RequiredArgsConstructor;
import me.whereareiam.conditia.Conditions;
import me.whereareiam.conditia.DeferredPlace;
import me.whereareiam.conditia.exception.ConditionException;
import me.whereareiam.yui.api.Reloadable;
import me.whereareiam.yui.api.atlas.Atlas;
import me.whereareiam.yui.feeds.condition.FeedParts;
import me.whereareiam.yui.feeds.digest.DigestView;
import me.whereareiam.yui.feeds.model.FeedRoutes;
import me.whereareiam.yui.feeds.model.RouteSettings;
import me.whereareiam.yui.feeds.post.EventEmbeds;
import me.whereareiam.yui.feeds.type.PostLook;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

/**
 * The routes of {@code routes/}, in their order, bound as the plugin starts and again on {@code /yui reload}: each
 * channel and mentioned role found through Atlas and each {@code when} bound to the event. A route that is at
 * {@link me.whereareiam.yui.feeds.model.RouteSettings#fault() fault}, names a channel, a role or a condition that does
 * not exist, or posts with an embed that has a fault ({@link EventEmbeds}, {@link DigestView}), stops the start or the
 * reload with its path.
 */
@Component
@RequiredArgsConstructor
public class Routes implements Reloadable {
	private final AtomicReference<List<Route>> bound = new AtomicReference<>(List.of());
	private final AtomicReference<Boolean> running = new AtomicReference<>(false);

	private final @NotNull ObjectProvider<FeedRoutes> settings;
	private final @NotNull Conditions conditions;
	private final @NotNull Atlas atlas;
	private final @NotNull EventEmbeds embeds;
	private final @NotNull DigestView digests;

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
	 * @return the routes, in the order of {@code routes/}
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
			FeedRoutes files = settings.getObject();
			for (Map.Entry<String, RouteSettings> entry : files.getRoutes().entrySet())
				routes.add(bind(files.getFiles().get(entry.getKey()), entry.getKey(), entry.getValue()));
		} catch (IllegalArgumentException | ConditionException refused) {
			close(routes);
			throw refused;
		}

		close(bound.getAndSet(List.copyOf(routes)));
	}

	private Route bind(String file, String name, RouteSettings route) {
		String path = "routes/" + file + " at " + name;
		route.fault().ifPresent(fault -> {
			throw new IllegalArgumentException(path + " " + fault);
		});
		List<String> faults = new ArrayList<>(route.getLook() == PostLook.EMBED ? embeds.faults(route) : List.of());
		if (route.getDigest() != null) faults.addAll(digests.faults());
		if (!faults.isEmpty()) throw new IllegalArgumentException(path + " posts with embeds that are wrong: " + String.join("; ", faults));

		long channel = atlas.id(Objects.requireNonNull(route.getChannel()));
		Long mention = route.getMention() == null ? null : atlas.id(route.getMention());
		DeferredPlace when = conditions.deferredPlace(path + ".when", route.getWhen(), FeedParts.EVENT);

		return new Route(name, route, channel, mention, when);
	}

	private static void close(List<Route> routes) {
		routes.forEach(route -> route.getWhen().close());
	}
}
