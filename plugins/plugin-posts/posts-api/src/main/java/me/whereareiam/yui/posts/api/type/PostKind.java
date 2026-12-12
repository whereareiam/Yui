package me.whereareiam.yui.posts.api.type;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * How a post stays in its channel.
 */
public enum PostKind {
	/**
	 * One message, edited in place when the post changes: the same message and link for good. For a channel only
	 * Yui writes in, such as the rules.
	 */
	@JsonProperty("kept")
	KEPT,

	/**
	 * Kept as the newest message of a channel people talk in: once enough was written after it and the channel went
	 * quiet, Yui deletes it and posts it again at the bottom.
	 */
	@JsonProperty("newest")
	NEWEST
}
