package me.whereareiam.yui.feeds.api.model;

import lombok.Builder;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * One commit of a push.
 */
@Getter
@Builder
public final class FeedCommit {
	/**
	 * Its id, of which a post shows the first seven characters.
	 */
	private final @NotNull String sha;
	/**
	 * Its message, of which a post shows the first line.
	 */
	private final @NotNull String message;
	private final @NotNull String url;
	/**
	 * Who wrote it, by name.
	 */
	private final @Nullable String author;
}
