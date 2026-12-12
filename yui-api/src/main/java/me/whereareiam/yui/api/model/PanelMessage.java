package me.whereareiam.yui.api.model;

import lombok.Value;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The message a kept panel stands in, as Yui remembers it across restarts.
 *
 * <pre>{@code
 * persistence.save(new PanelMessage("rules", channel, message.getIdLong(), digest));
 * }</pre>
 */
@Value
public class PanelMessage {
	/**
	 * The panel's id.
	 */
	@NotNull String panel;

	/**
	 * The channel the message is in, by id.
	 */
	long channel;

	/**
	 * The message, by id.
	 */
	long message;

	/**
	 * A digest of what the message shows, to tell whether the panel changed.
	 */
	@Nullable String digest;
}
