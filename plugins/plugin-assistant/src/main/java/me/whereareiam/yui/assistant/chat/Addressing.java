package me.whereareiam.yui.assistant.chat;

import lombok.RequiredArgsConstructor;
import lombok.Value;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.conditia.DeferredPlace;
import me.whereareiam.conditia.result.Verdict;
import me.whereareiam.parley.feature.trigger.conditia.TriggerParts;
import me.whereareiam.parley.feature.trigger.model.Heard;
import me.whereareiam.parley.model.chat.ChatScope;
import me.whereareiam.yui.api.atlas.Atlas;
import me.whereareiam.yui.api.permission.RequirementChecks;
import me.whereareiam.yui.assistant.agent.RunningAgent;
import me.whereareiam.yui.assistant.model.config.agent.AgentEntry;
import me.whereareiam.yui.assistant.type.AgentMode;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Decides which agent, if any, answers a message, and in which scope. A help agent answers every new post or
 * question in its channels and the follow-ups of whoever asked. A chat agent answers when its triggers hold for the
 * message and its author, and then listens to that channel for a while, answering what the model judges meant for
 * it. The first agent of {@code agents/} that answers wins.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class Addressing {
	private final Map<String, Instant> listening = new ConcurrentHashMap<>();
	private final Map<Long, Instant> spoken = new ConcurrentHashMap<>();

	private final @NotNull Clock clock;
	private final @NotNull RequirementChecks checks;
	private final @NotNull Atlas atlas;

	/**
	 * Notes a message in a channel and says how quiet the channel was before it. It runs on Discord's thread, in the
	 * order messages arrive.
	 *
	 * @param channel the channel's id
	 * @return how long the channel was quiet, or {@code null} when no message was seen there since Yui started
	 */
	public @Nullable Duration spoke(long channel) {
		Instant now = clock.instant();
		Instant before = spoken.put(channel, now);

		return before == null ? null : Duration.between(before, now);
	}

	/**
	 * The agent that answers a message: the first of the agents, in order, that does. A chat agent's triggers are
	 * checked through Yui's {@link RequirementChecks}, which never waits on Discord.
	 *
	 * @param message the message, by a member in a server
	 * @param agents  the running agents, in order
	 * @param quiet   how quiet its channel was before it
	 * @return completes with the agent, the scope and whether it only listens; empty when none answers
	 */
	public @NotNull CompletableFuture<Optional<Address>> of(
			@NotNull Message message,
			@NotNull List<RunningAgent> agents,
			@Nullable Duration quiet
	) {
		return first(message, agents, 0, quiet);
	}

	private CompletableFuture<Optional<Address>> first(Message message, List<RunningAgent> agents, int index, Duration quiet) {
		if (index == agents.size()) return CompletableFuture.completedFuture(Optional.empty());

		RunningAgent agent = agents.get(index);
		CompletableFuture<Optional<Address>> address = agent.getEntry().getMode() == AgentMode.HELP
				? CompletableFuture.completedFuture(help(message, agent))
				: chat(message, agent, quiet);

		return address.thenCompose(found -> found.isPresent()
				? CompletableFuture.completedFuture(found)
				: first(message, agents, index + 1, quiet));
	}

	private Optional<Address> help(Message message, RunningAgent agent) {
		MessageChannel channel = message.getChannel();
		Set<Long> channels = channels(agent.getEntry());
		boolean answered = channel instanceof ThreadChannel thread
				? channels.contains(thread.getParentChannel().getIdLong()) && asker(message, thread)
				: channels.contains(channel.getIdLong());

		return answered ? Optional.of(new Address(agent, scope(agent.getEntry(), message), false)) : Optional.empty();
	}

	// A thread's starter, which in a forum has the thread's id, or a later message of whoever opened it.
	private static boolean asker(Message message, ThreadChannel thread) {
		return message.getIdLong() == thread.getIdLong() || message.getAuthor().getIdLong() == thread.getOwnerIdLong();
	}

	private CompletableFuture<Optional<Address>> chat(Message message, RunningAgent agent, Duration quiet) {
		MessageChannel channel = message.getChannel();
		long home = channel instanceof ThreadChannel thread ? thread.getParentChannel().getIdLong() : channel.getIdLong();
		Set<Long> channels = channels(agent.getEntry());
		DeferredPlace triggers = agent.getTriggers();
		if (triggers == null || !channels.contains(home) && !channels.contains(channel.getIdLong()))
			return CompletableFuture.completedFuture(Optional.empty());

		return triggered(triggers, message, quiet).thenApply(passed -> listen(message, agent, passed));
	}

	// Triggered, the agent answers and then listens to the channel for a while; otherwise it answers while it listens.
	private Optional<Address> listen(Message message, RunningAgent agent, boolean triggered) {
		String key = agent.getName() + ":" + message.getChannel().getId();
		Instant now = clock.instant();
		if (triggered) {
			listening.put(key, now.plusSeconds(agent.getEntry().getListen().getSeconds()));
			return Optional.of(new Address(agent, scope(agent.getEntry(), message), false));
		}

		Instant until = listening.get(key);
		if (until == null || !now.isBefore(until)) return Optional.empty();

		return Optional.of(new Address(agent, scope(agent.getEntry(), message), true));
	}

	// The agent's channels by id; Atlas names are read at every message, so a renamed or reloaded name takes at once.
	private Set<Long> channels(AgentEntry entry) {
		return entry.getChannels().stream().flatMap(channel -> atlas.ids(channel).stream()).collect(Collectors.toSet());
	}

	private CompletableFuture<Boolean> triggered(DeferredPlace triggers, Message message, Duration quiet) {
		Heard heard = heard(message, quiet);

		return checks.check(triggers, message, situation -> situation.and(TriggerParts.HEARD, heard)).thenApply(verdict -> {
			if (verdict instanceof Verdict.Broken broken)
				log.warn("[Assistant] The trigger {} of {} broke", broken.condition(), broken.path(), broken.error());

			return verdict.passed();
		});
	}

	/**
	 * A Discord message as what an agent heard.
	 *
	 * @param message the message
	 * @param quiet   how quiet its channel was before it
	 * @return what the agent heard
	 */
	public static @NotNull Heard heard(@NotNull Message message, @Nullable Duration quiet) {
		long self = message.getJDA().getSelfUser().getIdLong();
		Message replied = message.getReferencedMessage();
		boolean mention = message.getMentions().getUsers().stream().anyMatch(user -> user.getIdLong() == self);

		return new Heard(message.getContentRaw(), mention, replied != null && replied.getAuthor().getIdLong() == self, quiet);
	}

	private static ChatScope scope(AgentEntry entry, Message message) {
		return switch (entry.getScope()) {
			case CHANNEL -> ChatScope.channel(message.getChannel().getId());
			case THREAD -> ChatScope.thread(message.getChannel().getId());
			case MEMBER -> ChatScope.member(message.getAuthor().getId());
		};
	}

	/**
	 * Who answers a message: the agent, whose history it reads, and whether it only listens, so it may stay silent.
	 */
	@Value
	public static class Address {
		@NotNull RunningAgent agent;
		@NotNull ChatScope scope;
		boolean listening;
	}
}
