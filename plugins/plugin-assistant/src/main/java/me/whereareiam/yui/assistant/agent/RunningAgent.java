package me.whereareiam.yui.assistant.agent;

import lombok.Value;
import me.whereareiam.conditia.DeferredPlace;
import me.whereareiam.parley.Agent;
import me.whereareiam.parley.AgentFeature;
import me.whereareiam.parley.feature.knowledge.sandbox.FolderSandbox;
import me.whereareiam.parley.feature.standing.points.ImpressionJudges;
import me.whereareiam.parley.feature.standing.points.PointsStanding;
import me.whereareiam.parley.feature.standing.points.StandingFeature;
import me.whereareiam.parley.judge.ListenJudge;
import me.whereareiam.yui.assistant.agent.model.config.AgentEntry;
import me.whereareiam.yui.assistant.agent.model.config.MessageJudgeEntry;
import me.whereareiam.yui.assistant.agent.standing.model.config.StandingEntry;
import me.whereareiam.yui.assistant.behaviour.Piece;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * An agent as it runs: its entry of {@code agents/}, the parts Parley builds it of, its sandbox, its standing, its
 * triggers, and its situational pieces. What depends on one message, such as the member's profile, joins when it answers
 * that message.
 */
@Value
public class RunningAgent {
	@NotNull String name;
	@NotNull AgentEntry entry;
	@NotNull AgentParts parts;
	@Nullable FolderSandbox sandbox;

	/**
	 * How it regards each member, when its entry has a {@code standing}.
	 */
	@Nullable PointsStanding standing;

	/**
	 * What addresses it; closed when the agents are built again.
	 */
	@NotNull DeferredPlace triggers;

	/**
	 * What makes it consider a message that did not trigger it, when its entry names something; closed when the agents are
	 * built again.
	 */
	@Nullable DeferredPlace considers;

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
	 * Parley's judge for one message that did not trigger the agent, when its entry has one: a chat agent's
	 * {@code listen-judge} or a help agent's {@code request-judge}.
	 *
	 * @param name Yui's name in the message's server, which the judge's question may ask about
	 * @return the judge, or empty when the agent decides itself whether it answers
	 * @throws IllegalArgumentException when the judge is unknown
	 */
	public @NotNull Optional<ListenJudge> judge(@NotNull String name) {
		MessageJudgeEntry judge = entry.judge();
		if (judge == null) return Optional.empty();

		return Optional.of(parts.listenJudge(ParleyMapping.judge(judge, entry, name)));
	}

	/**
	 * The same judge for one message that names the agent: whether it is said to the agent.
	 *
	 * @param name Yui's name in the message's server
	 * @return the judge, or empty when the agent decides itself
	 * @throws IllegalArgumentException when the judge is unknown
	 */
	public @NotNull Optional<ListenJudge> namedJudge(@NotNull String name) {
		MessageJudgeEntry judge = entry.judge();
		if (judge == null) return Optional.empty();

		return Optional.of(parts.listenJudge(ParleyMapping.named(judge, name)));
	}

	/**
	 * The same judge for one message that is only about the agent: whether one of its commands does what the talk is about.
	 *
	 * @param name     Yui's name in the message's server
	 * @param commands its commands, one a line
	 * @return the judge, or empty when the agent decides itself
	 * @throws IllegalArgumentException when the judge is unknown
	 */
	public @NotNull Optional<ListenJudge> commandsJudge(@NotNull String name, @NotNull String commands) {
		MessageJudgeEntry judge = entry.judge();
		if (judge == null) return Optional.empty();

		return Optional.of(parts.listenJudge(ParleyMapping.commands(judge, name, commands)));
	}

	/**
	 * Its standing for one message, which judges how the message came across and tells the agent how it regards its writer.
	 *
	 * @param name Yui's name in the message's server
	 * @return the feature, or empty when the agent has no standing
	 * @throws IllegalArgumentException when the standing's judge is unknown
	 */
	public @NotNull Optional<StandingFeature> standing(@NotNull String name) {
		StandingEntry settings = entry.getStanding();
		if (standing == null || settings == null) return Optional.empty();

		return Optional.of(new StandingFeature(standing,
				ImpressionJudges.of(name, question -> parts.listenJudge(ParleyMapping.impression(settings, question)))));
	}

	/**
	 * Closes its conditions, as the agents are built again.
	 */
	void close() {
		triggers.close();
		if (considers != null) considers.close();
		pieces.forEach(piece -> piece.getWhen().close());
	}
}
