package me.whereareiam.yui.assistant.chat.answer;

import lombok.Value;
import me.whereareiam.parley.AgentFeature;
import me.whereareiam.yui.assistant.tool.ReactionFeature;
import me.whereareiam.yui.assistant.tool.StaffFeature;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * An agent's features for one message, and its staff help and reactions among them, which tell after the answer whether
 * staff help was offered and whether the agent reacted; and the watch of the member's standing, which calls for help
 * when the answer let it fall into the alert's band.
 */
@Value
public class BoundFeatures {
	@NotNull List<AgentFeature> features;
	@Nullable StaffFeature staff;
	@Nullable ReactionFeature reactions;
	@Nullable StandingWatch standing;

	/**
	 * @return whether the agent reacted to the message while answering
	 */
	public boolean reacted() {
		return reactions != null && reactions.reacted();
	}
}
