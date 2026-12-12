package me.whereareiam.yui.api.type.panel;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * How a panel stays in its channel.
 *
 * <pre>{@code
 * Panel.Placement.pinned().getKind(); // PanelKind.PINNED
 * }</pre>
 */
public enum PanelKind {
	/**
	 * One message, edited in place when the panel changes: the same message and link for good. For a channel only Yui
	 * writes in, such as the rules.
	 */
	@JsonProperty("kept")
	KEPT,

	/**
	 * Kept as the newest message of a channel people talk in: once enough was written after it and the channel went
	 * quiet, Yui deletes it and posts it again at the bottom.
	 */
	@JsonProperty("newest")
	NEWEST,

	/**
	 * Kept in place like {@link #KEPT}, and pinned in its channel, so members find it among the pins of a busy channel,
	 * such as a voice room's chat.
	 */
	@JsonProperty("pinned")
	PINNED
}
