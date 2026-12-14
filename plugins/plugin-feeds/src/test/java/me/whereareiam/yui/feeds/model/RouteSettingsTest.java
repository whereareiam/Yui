package me.whereareiam.yui.feeds.model;

import me.whereareiam.yui.api.atlas.ref.ChannelRef;
import me.whereareiam.yui.feeds.type.PostLook;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A route's look, embeds by default, and what keeps a route from routing.
 */
class RouteSettingsTest {
	@Test
	void aRouteWithoutALook_PostsEmbeds() {
		RouteSettings route = RouteSettings.builder().event(EventFilter.of("push")).channel(ChannelRef.of("development")).build();

		assertEquals(PostLook.EMBED, route.getLook());
		assertEquals(Optional.empty(), route.fault());
	}

	@Test
	void aRouteWithoutEventsOrChannel_IsAtFault() {
		assertEquals(Optional.of("names no events"), RouteSettings.builder().channel(ChannelRef.of("development")).build().fault());
		assertEquals(Optional.of("names no channel"), RouteSettings.builder().event(EventFilter.of("push")).build().fault());
	}

	@Test
	void anAnnouncement_TakesReleasesAlone() {
		RouteSettings route = RouteSettings.builder()
				.event(EventFilter.of("release"))
				.event(EventFilter.of("push"))
				.channel(ChannelRef.of("announcements"))
				.look(PostLook.ANNOUNCEMENT)
				.build();

		assertTrue(route.fault().orElseThrow().startsWith("has the look announcement"));
	}

	@Test
	void aLook_IsNamedInAnyCase_AndAnUnknownOneIsRefused() {
		assertEquals(PostLook.ANNOUNCEMENT, PostLook.of("Announcement"));
		assertThrows(IllegalArgumentException.class, () -> PostLook.of("banner"));
	}
}
