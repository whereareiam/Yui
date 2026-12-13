package me.whereareiam.yui.assistant.behaviour;

import lombok.Value;
import me.whereareiam.conditia.DeferredPlace;
import org.jetbrains.annotations.NotNull;

/**
 * A situational piece of an agent's behaviour as it runs: its conditions, bound, and the paragraph they let in.
 */
@Value
public class Piece {
	/**
	 * When it joins, about the actor and the message heard; closed when the agents are built again.
	 */
	@NotNull DeferredPlace when;

	/**
	 * The paragraph.
	 */
	@NotNull String say;
}
