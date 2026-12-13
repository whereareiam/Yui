package me.whereareiam.yui.feeds.api;

import me.whereareiam.yui.feeds.api.model.FeedEvent;
import org.jetbrains.annotations.NotNull;

/**
 * Where a source hands Feeds what it received: Feeds posts each event to the channels whose routes take it, at most once
 * in each channel. A source is a plugin that depends on {@code feeds} and has this injected.
 *
 * <pre>{@code
 * @Component
 * @RequiredArgsConstructor
 * public class ModrinthPoller {
 *     private final FeedPublisher feeds;
 *
 *     void found(FeedEvent version) {
 *         feeds.publish(version);
 *     }
 * }
 * }</pre>
 */
public interface FeedPublisher {
	/**
	 * Routes an event and posts it, after this returns. An event of an ignored sender is dropped.
	 *
	 * @param event what happened
	 * @throws IllegalArgumentException when its action is not one of its kind's, or it has none and its kind has some
	 */
	void publish(@NotNull FeedEvent event);
}
