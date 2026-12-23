package me.whereareiam.yui.feeds.model;

import com.fasterxml.jackson.databind.ObjectMapper;
import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.style.embed.model.config.Embed;
import me.whereareiam.yui.api.style.model.config.StyleColor;
import me.whereareiam.yui.api.type.ConfigurationType;
import me.whereareiam.yui.common.configuration.ConfiguraConfiguration;
import me.whereareiam.yui.feeds.api.type.EventAction;
import me.whereareiam.yui.feeds.api.type.EventKind;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.Objects;

import static me.whereareiam.yui.feeds.FeedsTestbed.event;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A route's {@code events}, a list of events with Feeds' own embeds or a map of events to embeds.
 */
class RouteEventsTest {
	private final ObjectMapper mapper = ConfiguraConfiguration.build(ConfigurationType.YAML, MappedAtlas::empty).mapper();

	@Test
	void aList_TakesItsEventsWithFeedsOwnEmbeds() throws IOException {
		RouteEvents events = read("[push, pull_request.merged]");

		assertEquals(List.of("push", "pull_request.merged"), events.all().stream().map(entry -> entry.filter().toString()).toList());
		assertTrue(events.all().stream().allMatch(entry -> entry.embed() == null));
	}

	@Test
	void aMap_GivesEachEventAnEmbed_ByNameOrWrittenInPlace_OrFeedsOwn() throws IOException {
		RouteEvents events = read("""
				push: ~
				issue: my-issue
				issue.closed: { extends: my-issue, color: "#000000", title: "Closed: {subject}" }
				""");

		assertNull(events.all().get(0).embed());
		assertEquals("my-issue", Objects.requireNonNull(events.all().get(1).embed()).getBase());
		Embed closed = Objects.requireNonNull(events.all().get(2).embed());
		assertEquals("my-issue", closed.getBase());
		assertEquals(StyleColor.hex("#000000"), closed.getColor());
		assertEquals("Closed: {subject}", closed.getTitle());
	}

	@Test
	void anEventsEmbed_IsItsKindAndActionsBeforeItsKinds() throws IOException {
		RouteEvents events = read("""
				issue: my-issue
				issue.closed: my-closed-issue
				""");

		assertEquals("my-closed-issue", events.embed(event(EventKind.ISSUE, EventAction.CLOSED).build()).map(Embed::getBase).orElseThrow());
		assertEquals("my-issue", events.embed(event(EventKind.ISSUE, EventAction.OPENED).build()).map(Embed::getBase).orElseThrow());
	}

	private RouteEvents read(String yaml) throws IOException {
		return mapper.readValue(yaml, RouteEvents.class);
	}
}
