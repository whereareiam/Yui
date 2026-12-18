package me.whereareiam.yui.feeds.api.model;

import lombok.Builder;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Who did what an event tells, at the service: the post is headed by them.
 */
@Getter
@Builder
public final class FeedSender {
	/**
	 * Their name at the service, which {@code feeds:sender} and the ignored senders match.
	 */
	private final @NotNull String name;
	/**
	 * Their profile, which the post's header links; null when the service shows none.
	 */
	private final @Nullable String url;
	/**
	 * Their picture, which the post's header shows; null when the service gives none.
	 */
	private final @Nullable String avatar;
}
