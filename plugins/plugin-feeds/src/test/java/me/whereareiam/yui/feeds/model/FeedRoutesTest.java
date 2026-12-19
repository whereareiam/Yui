package me.whereareiam.yui.feeds.model;

import me.whereareiam.yui.api.atlas.ref.ChannelRef;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The routes of all files in {@code routes/}, in the order of the files' paths and then of each file.
 */
class FeedRoutesTest {
	@Test
	void theRoutesOfAllFiles_AreInOrder_EachWithItsFile() {
		Map<String, Map<String, RouteSettings>> files = new LinkedHashMap<>();
		files.put("development", ordered("pushes", "stars"));
		files.put("products/identica", ordered("identica"));

		FeedRoutes routes = new FeedRoutes(files);

		assertEquals(List.of("pushes", "stars", "identica"), List.copyOf(routes.getRoutes().keySet()));
		assertEquals("products/identica", routes.getFiles().get("identica"));
	}

	private static Map<String, RouteSettings> ordered(String... names) {
		Map<String, RouteSettings> routes = new LinkedHashMap<>();
		for (String name : names)
			routes.put(name, RouteSettings.builder()
					.events(RouteEvents.of(EventFilter.of("push")))
					.channel(ChannelRef.of("development"))
					.build());

		return routes;
	}
}
