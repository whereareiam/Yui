package me.whereareiam.yui.assistant.chat.answer;

import lombok.Value;
import me.whereareiam.parley.AgentFeature;
import me.whereareiam.yui.assistant.tool.StaffFeature;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * An agent's features for one message, and its staff help among them, which tells after the answer whether staff
 * help was offered.
 */
@Value
public class BoundFeatures {
	@NotNull List<AgentFeature> features;
	@Nullable StaffFeature staff;
}
