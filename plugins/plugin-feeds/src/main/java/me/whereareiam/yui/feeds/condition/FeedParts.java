package me.whereareiam.yui.feeds.condition;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.conditia.model.Part;
import me.whereareiam.yui.feeds.api.model.FeedEvent;

/**
 * The part a route's {@code when} is checked with: the event it routes. Feeds' conditions are about it.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class FeedParts {
	public static final Part<FeedEvent> EVENT = Part.of("event", FeedEvent.class);
}
