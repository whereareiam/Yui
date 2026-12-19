package me.whereareiam.yui.feeds.model;

import me.whereareiam.yui.api.atlas.ref.ChannelRef;
import me.whereareiam.yui.api.model.config.style.embed.Embed;
import me.whereareiam.yui.feeds.type.PostLook;
import org.junit.jupiter.api.Test;

import java.util.List;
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
		RouteSettings route = RouteSettings.builder()
				.events(RouteEvents.of(EventFilter.of("push")))
				.channel(ChannelRef.of("development"))
				.build();

		assertEquals(PostLook.EMBED, route.getLook());
		assertEquals(Optional.empty(), route.fault());
	}

	@Test
	void aRouteWithoutEventsOrChannel_IsAtFault() {
		assertEquals(Optional.of("names no events"), RouteSettings.builder().channel(ChannelRef.of("development")).build().fault());
		RouteSettings unplaced = RouteSettings.builder().events(RouteEvents.of(EventFilter.of("push"))).build();

		assertEquals(Optional.of("names no channel"), unplaced.fault());
	}

	@Test
	void anAnnouncement_TakesReleasesAlone() {
		RouteSettings route = RouteSettings.builder()
				.events(RouteEvents.of(EventFilter.of("release"), EventFilter.of("push")))
				.channel(ChannelRef.of("announcements"))
				.look(PostLook.ANNOUNCEMENT)
				.build();

		assertTrue(route.fault().orElseThrow().startsWith("has the look announcement"));
	}

	@Test
	void anAnnouncement_TakesNoEmbeds() {
		RouteSettings route = RouteSettings.builder()
				.events(new RouteEvents(List.of(new RouteEvents.Entry(EventFilter.of("release"), Embed.of("feeds:release")))))
				.channel(ChannelRef.of("announcements"))
				.look(PostLook.ANNOUNCEMENT)
				.build();

		assertEquals(Optional.of("has the look announcement, which posts a message, so its events take no embeds"), route.fault());
	}

	@Test
	void aLook_IsNamedInAnyCase_AndAnUnknownOneIsRefused() {
		assertEquals(PostLook.ANNOUNCEMENT, PostLook.of("Announcement"));
		assertThrows(IllegalArgumentException.class, () -> PostLook.of("banner"));
	}
}
