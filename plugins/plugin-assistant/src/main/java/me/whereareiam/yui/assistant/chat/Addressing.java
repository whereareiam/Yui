package me.whereareiam.yui.assistant.chat;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import lombok.With;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.conditia.DeferredPlace;
import me.whereareiam.conditia.result.Verdict;
import me.whereareiam.parley.feature.trigger.conditia.TriggerParts;
import me.whereareiam.parley.feature.trigger.model.Heard;
import me.whereareiam.parley.model.chat.ChatScope;
import me.whereareiam.yui.api.atlas.Atlas;
import me.whereareiam.yui.api.permission.RequirementChecks;
import me.whereareiam.yui.assistant.agent.RunningAgent;
import me.whereareiam.yui.assistant.agent.model.config.AgentEntry;
import me.whereareiam.yui.assistant.type.AgentMode;
import me.whereareiam.yui.assistant.type.Attention;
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
 * Decides which agent, if any, answers a message, and in which scope. Every agent answers when its triggers hold for
 * the message and its author. A message that holds what an agent considers, such as its name, reaches the agent too, which
 * may stay silent on it. A help agent overhears every other message in its channels and their threads, and answers
 * the ones that ask for help with its topics. A chat agent then listens to that channel for a while, answering what is
 * judged meant for it. The first agent of {@code agents/} that answers wins.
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
	 * The agent that answers a message: the first of the agents, in order, that does. The triggers are checked through
	 * Yui's {@link RequirementChecks}, which never waits on Discord.
	 *
	 * @param message the message, by a member in a server
	 * @param agents  the running agents, in order
	 * @param quiet   how quiet its channel was before it
	 * @return completes with the agent, the scope and how the message concerns the agent; empty when none answers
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

		return address(message, agent, quiet).thenCompose(found -> found.isPresent()
				? CompletableFuture.completedFuture(found)
				: first(message, agents, index + 1, quiet));
	}

	private CompletableFuture<Optional<Address>> address(Message message, RunningAgent agent, Duration quiet) {
		MessageChannel channel = message.getChannel();
		long home = channel instanceof ThreadChannel thread ? thread.getParentChannel().getIdLong() : channel.getIdLong();
		Set<Long> channels = channels(agent.getEntry());
		if (!channels.contains(home) && !channels.contains(channel.getIdLong())) return CompletableFuture.completedFuture(Optional.empty());

		return attention(message, agent, quiet).thenApply(attention -> agent.getEntry().getMode() == AgentMode.HELP
				? Optional.of(new Address(agent, scope(agent.getEntry(), message), attention))
				: listen(message, agent, attention));
	}

	// The triggers come first, so a mention that also names the agent addresses it.
	private CompletableFuture<Attention> attention(Message message, RunningAgent agent, Duration quiet) {
		return holds(agent.getTriggers(), message, quiet).thenCompose(triggered -> {
			if (triggered) return CompletableFuture.completedFuture(Attention.ADDRESSED);
			if (agent.getConsiders() == null) return CompletableFuture.completedFuture(Attention.OVERHEARD);

			return holds(agent.getConsiders(), message, quiet).thenApply(named -> named ? Attention.NAMED : Attention.OVERHEARD);
		});
	}

	// Triggered or named, a chat agent hears the message and then listens to the channel for a while; otherwise it hears
	// the message only while it listens.
	private Optional<Address> listen(Message message, RunningAgent agent, Attention attention) {
		String key = agent.getName() + ":" + message.getChannel().getId();
		Instant now = clock.instant();
		if (attention != Attention.OVERHEARD) {
			listening.put(key, now.plusSeconds(agent.getEntry().getListen().getSeconds()));
			return Optional.of(new Address(agent, scope(agent.getEntry(), message), attention));
		}

		Instant until = listening.get(key);
		if (until == null || !now.isBefore(until)) return Optional.empty();

		return Optional.of(new Address(agent, scope(agent.getEntry(), message), attention));
	}

	// The agent's channels by id; Atlas names are read at every message, so a renamed or reloaded name takes at once.
	private Set<Long> channels(AgentEntry entry) {
		return entry.getChannels().stream().flatMap(channel -> atlas.ids(channel).stream()).collect(Collectors.toSet());
	}

	private CompletableFuture<Boolean> holds(DeferredPlace place, Message message, Duration quiet) {
		Heard heard = heard(message, quiet);

		return checks.check(place, message, situation -> situation.and(TriggerParts.HEARD, heard)).thenApply(verdict -> {
			if (verdict instanceof Verdict.Broken broken)
				log.warn("[Assistant] The condition {} of {} broke", broken.condition(), broken.path(), broken.error());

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
	 * Who hears a message: the agent, whose history it reads, and how the message concerns it, which decides whether it
	 * may stay silent.
	 */
	@Value
	@AllArgsConstructor(access = AccessLevel.PRIVATE)
	public static class Address {
		@NotNull RunningAgent agent;
		@NotNull ChatScope scope;

		@With
		@NotNull Attention attention;

		/**
		 * The command it is about, as {@code /path: description}, when it is {@link Attention#DISCUSSED}.
		 */
		@Nullable String command;

		/**
		 * Creates the address of a message that is about no command.
		 *
		 * @param agent     the agent
		 * @param scope     whose history it reads
		 * @param attention how the message concerns it
		 */
		public Address(@NotNull RunningAgent agent, @NotNull ChatScope scope, @NotNull Attention attention) {
			this(agent, scope, attention, null);
		}

		/**
		 * The same address for a message that is about one of the agent's commands.
		 *
		 * @param command the command, as {@code /path: description}
		 * @return the address
		 */
		public @NotNull Address about(@NotNull String command) {
			return new Address(agent, scope, Attention.DISCUSSED, command);
		}
	}
}
