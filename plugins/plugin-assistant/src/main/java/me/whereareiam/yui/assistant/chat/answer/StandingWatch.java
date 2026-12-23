package me.whereareiam.yui.assistant.chat.answer;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import me.whereareiam.parley.feature.standing.Standing;
import me.whereareiam.parley.feature.standing.model.Stance;
import me.whereareiam.yui.assistant.agent.RunningAgent;
import me.whereareiam.yui.assistant.agent.standing.model.config.AlertEntry;
import me.whereareiam.yui.assistant.chat.StandingAlerts;
import me.whereareiam.yui.assistant.transcript.DiscordTranscript;
import net.dv8tion.jda.api.entities.Message;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * Watches a member's standing with an agent across one answer: when it falls into the band of the agent's
 * {@code standing.alert} with that answer, the agent calls for help. A member already in the band is not called about
 * again until their standing climbed out of it.
 */
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public final class StandingWatch {
	private final @NotNull RunningAgent agent;
	private final @NotNull AlertEntry alert;
	private final @NotNull Message message;
	private final @NotNull StandingAlerts alerts;
	private final @NotNull Stance before;

	/**
	 * Starts watching, before the agent answers.
	 *
	 * @param agent   the agent
	 * @param message the message it answers
	 * @param alerts  where a call for help goes
	 * @return the watch, or {@code null} when the agent has no standing or no alert
	 */
	public static @Nullable StandingWatch of(@NotNull RunningAgent agent, @NotNull Message message, @NotNull StandingAlerts alerts) {
		Standing standing = agent.getStanding();
		AlertEntry alert = agent.getEntry().getStanding() == null ? null : agent.getEntry().getStanding().getAlert();
		if (standing == null || alert == null) return null;

		return new StandingWatch(agent, alert, message, alerts, standing.stanceOf(DiscordTranscript.speaker(message)));
	}

	/**
	 * Looks at the member's standing after the answer, and calls for help when it fell into the band with it.
	 */
	public void answered() {
		Stance after = Objects.requireNonNull(agent.getStanding()).stanceOf(DiscordTranscript.speaker(message));
		if (after.getBand().equals(alert.getBand()) && !before.getBand().equals(alert.getBand()))
			alerts.fell(agent.getName(), alert, message, after);
	}
}
