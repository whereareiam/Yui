package me.whereareiam.yui.feeds.model;

import me.whereareiam.yui.feeds.api.type.EventAction;
import me.whereareiam.yui.feeds.api.type.EventKind;
import org.junit.jupiter.api.Test;

import static me.whereareiam.yui.feeds.FeedsTestbed.event;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Reads an entry of a route's {@code events}.
 */
class EventFilterTest {
	@Test
	void aKind_TakesEveryActionOfIt() {
		EventFilter filter = EventFilter.of("pull_request");

		assertTrue(filter.takes(event(EventKind.PULL_REQUEST, EventAction.OPENED).build()));
		assertTrue(filter.takes(event(EventKind.PULL_REQUEST, EventAction.MERGED).build()));
		assertFalse(filter.takes(event(EventKind.ISSUE, EventAction.OPENED).build()));
	}

	@Test
	void aKindAndAction_TakesThatActionAlone() {
		EventFilter filter = EventFilter.of("pull_request.changes_requested");

		assertTrue(filter.takes(event(EventKind.PULL_REQUEST, EventAction.CHANGES_REQUESTED).build()));
		assertFalse(filter.takes(event(EventKind.PULL_REQUEST, EventAction.APPROVED).build()));
		assertEquals("pull_request.changes_requested", filter.toString());
	}

	@Test
	void anUnknownKind_OrAnActionItsKindDoesNotHave_IsRefused() {
		assertThrows(IllegalArgumentException.class, () -> EventFilter.of("deployment"));
		assertThrows(IllegalArgumentException.class, () -> EventFilter.of("star.merged"));
	}
}
