package me.whereareiam.yui.assistant.agent;

import lombok.Value;
import me.whereareiam.parley.Agent;
import me.whereareiam.parley.AgentFeature;
import me.whereareiam.parley.Transcript;
import me.whereareiam.parley.common.Parley;
import me.whereareiam.parley.model.AgentSettings;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * What Parley builds an agent of for each message: its chains, its settings, its history and what it always has.
 */
@Value
public class AgentParts {
	@NotNull Parley parley;
	@NotNull AgentSettings settings;
	@NotNull Transcript transcript;
	@NotNull List<AgentFeature> features;

	/**
	 * Parley's agent for one message.
	 *
	 * @param bound the features bound to that message
	 * @return the agent
	 */
	public @NotNull Agent agent(@NotNull List<AgentFeature> bound) {
		List<AgentFeature> all = new ArrayList<>(features);
		all.addAll(bound);

		return parley.agent(settings, transcript, all);
	}
}
