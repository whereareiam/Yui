package me.whereareiam.yui.assistant.conversation.stage;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.parley.feature.standing.Standing;
import me.whereareiam.parley.model.chat.Speaker;
import me.whereareiam.yui.assistant.agent.RunningAgent;
import me.whereareiam.yui.assistant.chat.Addressing;
import me.whereareiam.yui.assistant.conversation.model.Done;
import me.whereareiam.yui.assistant.conversation.model.Played;
import me.whereareiam.yui.assistant.conversation.model.config.Conversation;
import me.whereareiam.yui.assistant.conversation.model.config.Line;
import me.whereareiam.yui.assistant.conversation.spending.exception.TokensSpentException;
import me.whereareiam.yui.assistant.entity.StandingEntity;
import me.whereareiam.yui.assistant.transcript.DiscordTranscript;
import net.dv8tion.jda.api.entities.Message;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.threeten.extra.MutableClock;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.BooleanSupplier;

/**
 * A conversation set up in its channel. Each message is heard and answered by the plugin's own classes, one after the other,
 * as they would arrive from Discord.
 */
@Slf4j
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
public final class Scene {
	/**
	 * The time between two messages: past an agent's cooldown, and within the time it listens.
	 */
	private static final Duration PAUSE = Duration.ofSeconds(20);

	private final @NotNull Conversation conversation;
	private final @NotNull Room room;
	private final @NotNull MutableClock clock;
	private final @NotNull List<RunningAgent> agents;
	private final @NotNull Memory.Regards regards;
	private final @NotNull Backstage backstage;

	/**
	 * Plays the conversation.
	 *
	 * @param stop whether to stop before the next message
	 * @return the messages that were played, with what Yui did
	 */
	public @NotNull List<Played> play(@NotNull BooleanSupplier stop) {
		begin();

		List<Played> played = new ArrayList<>();
		for (Line line : conversation.getChat()) {
			if (stop.getAsBoolean()) break;

			clock.add(PAUSE);
			Message message = room.write(line.getBy(), line.getSays(), line.isReply());
			Duration quiet = backstage.getAddressing().spoke(message.getChannel().getIdLong());
			answer(message, quiet);

			Done done = room.done();
			played.add(new Played(line, done.getSaid(), done.getReactions(), band(DiscordTranscript.speaker(message))));
		}

		return played;
	}

	// An answer that was cut short because the tokens are spent ends the conversation, not the run.
	private void answer(Message message, @Nullable Duration quiet) {
		try {
			heard(message, quiet).ifPresent(address -> backstage.getReplier().answer(message, address, quiet));
		} catch (TokensSpentException spent) {
			log.info("An answer was cut short: {}", spent.getMessage());
		}
	}

	private void begin() {
		Instant now = clock.instant();
		Set<String> people = new LinkedHashSet<>(conversation.getPoints().keySet());
		people.addAll(conversation.getForgiven().keySet());
		for (String name : people) {
			Instant forgiven = conversation.getForgiven().containsKey(name)
					? now.minusSeconds(conversation.getForgiven().get(name).getSeconds())
					: null;
			int points = conversation.getPoints().getOrDefault(name, 0);
			agents.forEach(agent -> regards.save(
					new StandingEntity(agent.getName() + ":" + room.id(name), points, now, forgiven)));
		}

		for (String said : conversation.getBefore()) {
			String[] parts = said.split(": ", 2);
			if (parts.length < 2) throw new IllegalArgumentException("before holds \"" + said + "\", not written as \"Name: text\"");

			clock.add(PAUSE);
			Message message = room.write(parts[0], parts[1], false);
			Duration quiet = backstage.getAddressing().spoke(message.getChannel().getIdLong());
			// She goes on listening after what was said to her, so the messages before are heard as well, only not answered.
			if (!parts[0].equals(Room.YUI)) heard(message, quiet);
		}
	}

	private Optional<Addressing.Address> heard(Message message, @Nullable Duration quiet) {
		return backstage.getAddressing().of(message, agents, quiet).join();
	}

	private @Nullable String band(Speaker speaker) {
		Standing standing = agents.getFirst().getStanding();

		return standing == null ? null : standing.stanceOf(speaker).getBand();
	}
}
