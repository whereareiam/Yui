package me.whereareiam.yui.assistant.agent;

import lombok.Value;
import me.whereareiam.conditia.DeferredPlace;
import me.whereareiam.parley.Agent;
import me.whereareiam.parley.AgentFeature;
import me.whereareiam.parley.feature.knowledge.sandbox.FolderSandbox;
import me.whereareiam.yui.assistant.behaviour.Piece;
import me.whereareiam.yui.assistant.model.config.agent.AgentEntry;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * An agent as it runs: its entry of {@code agents/}, the parts Parley builds it of, its sandbox, its triggers when it
 * chats, and its situational pieces. What depends on one message, such as the member's profile, joins when it answers
 * that message.
 */
@Value
public class RunningAgent {
	@NotNull String name;
	@NotNull AgentEntry entry;
	@NotNull AgentParts parts;
	@Nullable FolderSandbox sandbox;

	/**
	 * What addresses it, for a chat agent; closed when the agents are built again.
	 */
	@Nullable DeferredPlace triggers;

	/**
	 * Its situational pieces; closed when the agents are built again.
	 */
	@NotNull List<Piece> pieces;

	/**
	 * Parley's agent for one message.
	 *
	 * @param bound the features bound to that message
	 * @return the agent
	 */
	public @NotNull Agent agent(@NotNull List<AgentFeature> bound) {
		return parts.agent(bound);
	}

	/**
	 * Closes its triggers and pieces, as the agents are built again.
	 */
	void close() {
		if (triggers != null) triggers.close();
		pieces.forEach(piece -> piece.getWhen().close());
	}
}
