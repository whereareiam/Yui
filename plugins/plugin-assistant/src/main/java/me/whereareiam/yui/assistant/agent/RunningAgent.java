package me.whereareiam.yui.assistant.agent;

import lombok.Value;
import me.whereareiam.conditia.Place;
import me.whereareiam.parley.Agent;
import me.whereareiam.parley.feature.knowledge.sandbox.FolderSandbox;
import me.whereareiam.yui.assistant.model.config.agent.AgentEntry;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * An agent as it runs: its entry of {@code agents.yml}, Parley's agent, its sandbox when it has knowledge, and its
 * triggers when it chats.
 */
@Value
public class RunningAgent {
	@NotNull String name;
	@NotNull AgentEntry entry;
	@NotNull Agent agent;
	@Nullable FolderSandbox sandbox;

	/**
	 * What addresses it, for a chat agent; closed when the agents are built again.
	 */
	@Nullable Place triggers;
}
