package me.whereareiam.yui.assistant.agent;

import lombok.Value;
import me.whereareiam.parley.Agent;
import me.whereareiam.parley.AgentFeature;
import me.whereareiam.parley.Parley;
import me.whereareiam.parley.Transcript;
import me.whereareiam.parley.judge.ListenJudge;
import me.whereareiam.parley.model.AgentSettings;
import me.whereareiam.parley.model.judge.ListenSettings;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * What Parley builds an agent of for each message: its chains and judges, its settings, its history and what it always
 * has.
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

	/**
	 * Parley's listen judge of the agent for one message, which reads the agent's history.
	 *
	 * @param settings which judge, the question and the threshold
	 * @return the listen judge
	 * @throws IllegalArgumentException when the judge is unknown
	 */
	public @NotNull ListenJudge listenJudge(@NotNull ListenSettings settings) {
		return parley.listenJudge(settings, transcript);
	}
}
