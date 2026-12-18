package me.whereareiam.yui.feeds.model;

import me.whereareiam.yui.api.model.config.style.StyleColor;
import me.whereareiam.yui.feeds.api.type.EventAction;
import me.whereareiam.yui.feeds.api.type.EventKind;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static me.whereareiam.yui.feeds.FeedsTestbed.event;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * The colours of posts by kind and action, GitHub's by default, and the file's over them.
 */
class PostColorsTest {
	@Test
	void anActionsColour_GoesBeforeItsKinds_AndAKindWithoutOneHasNone() {
		PostColors colors = new PostColors(Map.of("pull_request", StyleColor.named("blue")), null);

		assertEquals(StyleColor.hex("#6F42C1"), colors.of(event(EventKind.PULL_REQUEST, EventAction.MERGED).build()));
		assertEquals(StyleColor.named("blue"), colors.of(event(EventKind.PULL_REQUEST, EventAction.APPROVED).build()));
		assertNull(colors.of(event(EventKind.STAR, null).build()));
		assertNull(colors.getDigest());
	}

	@Test
	void theFile_ReplacesADefault_OrTakesItAwayWithNone() {
		Map<String, StyleColor> events = new HashMap<>();
		events.put("push.forced", StyleColor.named("red"));
		events.put("comment", null);
		PostColors colors = new PostColors(events, StyleColor.hex("#7289DA"));

		assertEquals(StyleColor.named("red"), colors.of(event(EventKind.PUSH, EventAction.FORCED).build()));
		assertNull(colors.of(event(EventKind.COMMENT, EventAction.ON_ISSUE).build()));
		assertEquals(StyleColor.hex("#7289DA"), colors.getDigest());
	}

	@Test
	void aKeyNamingNoKindOrAnActionItsKindHasNot_IsRefused() {
		assertThrows(IllegalArgumentException.class, () -> new PostColors(Map.of("stars", StyleColor.named("red")), null));
		assertThrows(IllegalArgumentException.class, () -> new PostColors(Map.of("star.merged", StyleColor.named("red")), null));
	}
}
