package me.whereareiam.yui.assistant.chat;

import lombok.RequiredArgsConstructor;
import me.whereareiam.parley.model.answer.Usage;
import me.whereareiam.yui.api.limit.Allowance;
import me.whereareiam.yui.api.limit.Limit;
import me.whereareiam.yui.api.limit.Limits;
import me.whereareiam.yui.api.limit.Subject;
import me.whereareiam.yui.assistant.agent.RunningAgent;
import me.whereareiam.yui.assistant.agent.model.config.LimitsEntry;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * How often members may ask each agent, kept in Yui's {@link Limits}: a cooldown per member, and answers and tokens a
 * day per member and per agent, stored so a restart forgets none. A day starts with a subject's first use. A member
 * past a day's limit is told once, until that day ends.
 */
@Component
@RequiredArgsConstructor
public class AgentLimits {
	private static final Duration DAY = Duration.ofDays(1);

	/**
	 * How many tokens read from a provider's cache count as one: providers charge a fraction for them, on Claude a tenth
	 * at most.
	 */
	private static final int CACHE_READS_PER_TOKEN = 10;

	private final @NotNull Limits limits;
	private final @NotNull Clock clock;

	/**
	 * Whether an agent may answer a member now.
	 *
	 * @param agent  the agent
	 * @param member the member's id
	 * @return what it does
	 */
	public @NotNull Decision check(@NotNull RunningAgent agent, long member) {
		Subject asker = Subject.member(member);
		if (cooldownUntil(agent, member).isPresent()) return Decision.HOLD;

		for (Bound bound : bounds(agent, member)) {
			if (limits.check(bound.limit(), bound.subject()) instanceof Allowance.Waiting waiting) return told(agent, asker, waiting);
		}

		return Decision.ANSWER;
	}

	/**
	 * When a member's cooldown with an agent ends, while it runs.
	 *
	 * @param agent  the agent
	 * @param member the member's id
	 * @return the moment it ends, or empty when the member may ask now
	 */
	public @NotNull Optional<Instant> cooldownUntil(@NotNull RunningAgent agent, long member) {
		return limits.check(cooldown(agent), Subject.member(member)) instanceof Allowance.Waiting waiting
				? Optional.of(waiting.getUntil())
				: Optional.empty();
	}

	/**
	 * Counts what an agent spent on a member's message: its tokens always, and an answer when it posted one. Tokens
	 * read from the provider's cache count a tenth, all others in full.
	 *
	 * @param agent    the agent
	 * @param member   the member's id
	 * @param usage    the tokens the answer took
	 * @param answered whether it posted an answer, rather than staying silent
	 */
	public void spend(@NotNull RunningAgent agent, long member, @NotNull Usage usage, boolean answered) {
		long tokens = counted(usage);
		Subject asker = Subject.member(member);
		Subject whole = whole(agent);
		LimitsEntry entry = agent.getEntry().getLimits();
		if (tokens > 0) {
			limits.take(quota(agent, "member-tokens", entry.getTokensPerMember()), asker, tokens);
			limits.take(quota(agent, "agent-tokens", entry.getTokensPerAgent()), whole, tokens);
		}
		if (!answered) return;

		limits.take(cooldown(agent), asker);
		limits.take(quota(agent, "member-answers", entry.getPerMember()), asker);
		limits.take(quota(agent, "agent-answers", entry.getPerAgent()), whole);
	}

	private static long counted(Usage usage) {
		return (long) usage.getInput() + usage.getCacheWritten() + usage.getOutput() + usage.getCacheRead() / CACHE_READS_PER_TOKEN;
	}

	// Told once while the limit that was reached waits: a cooldown that ends when that window does.
	private Decision told(RunningAgent agent, Subject asker, Allowance.Waiting waiting) {
		Duration left = Duration.between(clock.instant(), waiting.getUntil());
		if (!left.isPositive()) return Decision.ANSWER;

		Limit told = Limit.cooldown("assistant:" + agent.getName() + ":told", left);

		return limits.take(told, asker).allowed() ? Decision.TELL : Decision.WAIT;
	}

	private static List<Bound> bounds(RunningAgent agent, long member) {
		LimitsEntry entry = agent.getEntry().getLimits();
		Subject asker = Subject.member(member);
		Subject whole = whole(agent);

		return List.of(
				new Bound(quota(agent, "member-answers", entry.getPerMember()), asker),
				new Bound(quota(agent, "agent-answers", entry.getPerAgent()), whole),
				new Bound(quota(agent, "member-tokens", entry.getTokensPerMember()), asker),
				new Bound(quota(agent, "agent-tokens", entry.getTokensPerAgent()), whole));
	}

	private static Limit cooldown(RunningAgent agent) {
		Duration wait = Duration.ofSeconds(agent.getEntry().getLimits().getCooldown().getSeconds());

		return Limit.cooldown("assistant:" + agent.getName() + ":cooldown", wait);
	}

	private static Limit quota(RunningAgent agent, String kind, long amount) {
		return Limit.quota("assistant:" + agent.getName() + ":" + kind, amount, DAY).stored();
	}

	private static Subject whole(RunningAgent agent) {
		return Subject.shared("assistant:" + agent.getName());
	}

	private record Bound(Limit limit, Subject subject) {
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
		 * It waits for the member's cooldown to end and answers then: the member wrote again too soon after its answer.
		 */
		HOLD,
		/**
		 * It stays silent: the member was already told a day's limit is reached.
		 */
		WAIT,
		/**
		 * It tells the member, once, that a day's limit is reached.
		 */
		TELL
	}
}
