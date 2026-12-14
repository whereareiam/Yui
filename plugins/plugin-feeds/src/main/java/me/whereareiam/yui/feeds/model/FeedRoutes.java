package me.whereareiam.yui.feeds.model;

import lombok.Getter;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The routes of the files in {@code plugins/feeds/routes/}, its subfolders included, which post events to channels. The
 * installation splits and names the files as it likes; the routes are in the order of the files' paths, then of each
 * file. Within one channel the first route that takes an event posts it, so it never posts twice in one place. A route's
 * name is taken once across the files, since its digest is kept by it.
 *
 * <pre>{@code
 * # routes/releases.yml
 * identica:
 *   when:
 *     - feeds:project: [whereareiam/Identica]
 *   events: [release.published]
 *   channel: release-changelog
 *   look: announcement
 *   mention: identica
 *
 * # routes/development.yml
 * stars:
 *   events: [star, fork, watch]
 *   channel: development
 *   digest: 1d
 * }</pre>
 */
@Getter
public class FeedRoutes {
	/**
	 * The routes by name, in order.
	 */
	private final @NotNull Map<String, RouteSettings> routes;
	/**
	 * The path inside {@code routes/} of each route's file, without its extension, by the route's name.
	 */
	private final @NotNull Map<String, String> files;

	/**
	 * @param files each file's routes by name, by the file's path inside {@code routes/}, sorted by that path
	 */
	public FeedRoutes(@NotNull Map<String, Map<String, RouteSettings>> files) {
		Map<String, RouteSettings> routes = new LinkedHashMap<>();
		Map<String, String> paths = new LinkedHashMap<>();
		files.forEach((path, entries) -> entries.forEach((name, route) -> {
			routes.put(name, route);
			paths.put(name, path);
		}));

		this.routes = Collections.unmodifiableMap(new LinkedHashMap<>(routes));
		this.files = Collections.unmodifiableMap(new LinkedHashMap<>(paths));
	}
}
