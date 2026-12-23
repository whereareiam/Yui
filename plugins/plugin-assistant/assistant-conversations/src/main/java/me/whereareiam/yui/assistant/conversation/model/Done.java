package me.whereareiam.yui.assistant.conversation.model;

import lombok.Value;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * What Yui did after a message.
 */
@Value
public class Done {
	/**
	 * Her messages.
	 */
	@NotNull List<String> said;

	/**
	 * The emojis she reacted with.
	 */
	@NotNull List<String> reactions;

	/**
	 * Creates what she did.
	 *
	 * @param said      her messages
	 * @param reactions the emojis she reacted with
	 */
	public Done(@NotNull List<String> said, @NotNull List<String> reactions) {
		this.said = List.copyOf(said);
		this.reactions = List.copyOf(reactions);
	}
}
