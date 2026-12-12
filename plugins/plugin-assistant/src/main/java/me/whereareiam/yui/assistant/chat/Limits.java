package me.whereareiam.yui.assistant.chat;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.assistant.agent.RunningAgent;
import me.whereareiam.yui.assistant.model.config.agent.LimitsEntry;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * How often members may ask each agent: a cooldown per member, and answers a day per member and per agent, counted
 * from midnight UTC. A member past the day's limit is told once.
 */
@Component
@RequiredArgsConstructor
public class Limits {
	private final Map<String, Instant> last = new HashMap<>();
	private final Map<String, Integer> members = new HashMap<>();
	private final Map<String, Integer> agents = new HashMap<>();
	private final Set<String> told = new HashSet<>();
	private LocalDate day = LocalDate.MIN;

	private final @NotNull Clock clock;

	/**
	 * Whether an agent may answer a member now.
	 *
	 * @param agent  the agent
	 * @param member the member's id
	 * @return what it does
	 */
	public synchronized @NotNull Decision check(@NotNull RunningAgent agent, @NotNull String member) {
		turnDay();
		LimitsEntry limits = agent.getEntry().getLimits();
		String key = agent.getName() + ":" + member;
		Instant previous = last.get(key);
		if (previous != null && clock.instant().isBefore(previous.plusSeconds(limits.getCooldown().getSeconds()))) return Decision.WAIT;

		boolean spent = members.getOrDefault(key, 0) >= limits.getPerMember()
				|| agents.getOrDefault(agent.getName(), 0) >= limits.getPerAgent();
		if (!spent) return Decision.ANSWER;

		return told.add(key) ? Decision.TELL : Decision.WAIT;
	}

	/**
	 * Counts an answer an agent gave a member.
	 *
	 * @param agent  the agent
	 * @param member the member's id
	 */
	public synchronized void spend(@NotNull RunningAgent agent, @NotNull String member) {
		turnDay();
		String key = agent.getName() + ":" + member;
		last.put(key, clock.instant());
		members.merge(key, 1, Integer::sum);
		agents.merge(agent.getName(), 1, Integer::sum);
	}

	private void turnDay() {
		LocalDate today = LocalDate.ofInstant(clock.instant(), ZoneOffset.UTC);
		if (today.equals(day)) return;

		day = today;
		members.clear();
		agents.clear();
		told.clear();
	}

	/**
	 * What an agent does with a member's message.
	 */
	public enum Decision {
		/**
		 * It answers.
		 */
		ANSWER,
		/**
		 * It stays silent: the member asked too soon, or was already told the day's limit is reached.
		 */
		WAIT,
		/**
		 * It tells the member, once, that the day's limit is reached.
		 */
		TELL
	}
}
