package me.whereareiam.yui.assistant.agent.store;

import lombok.RequiredArgsConstructor;
import me.whereareiam.parley.Transcript;
import me.whereareiam.parley.feature.memory.NoteStore;
import me.whereareiam.parley.feature.standing.StandingStore;
import me.whereareiam.yui.assistant.repository.NoteRepository;
import me.whereareiam.yui.assistant.repository.StandingRepository;
import me.whereareiam.yui.assistant.repository.TurnRepository;
import me.whereareiam.yui.assistant.transcript.DiscordTranscript;
import me.whereareiam.yui.assistant.transcript.MemberTranscript;
import net.dv8tion.jda.api.JDA;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.time.Clock;

/**
 * Where an agent keeps what lasts: its standing and notes in the database, and its history read from Discord or, for
 * scope {@code member}, kept in the database.
 */
@Component
@RequiredArgsConstructor
public class Stores {
	private final @NotNull StandingRepository standing;
	private final @NotNull NoteRepository notes;
	private final @NotNull TurnRepository turns;
	private final @NotNull JDA jda;
	private final @NotNull Clock clock;

	/**
	 * An agent's standing.
	 *
	 * @param agent the agent's name
	 * @return its store
	 */
	public @NotNull StandingStore standing(@NotNull String agent) {
		return new DatabaseStanding(standing, agent);
	}

	/**
	 * An agent's notes about members.
	 *
	 * @param agent the agent's name
	 * @return its store
	 */
	public @NotNull NoteStore notes(@NotNull String agent) {
		return new DatabaseNotes(notes, agent);
	}

	/**
	 * An agent's history.
	 *
	 * @param agent  the agent's name
	 * @param member whether it sees each member's own history, which no channel holds
	 * @return its transcript
	 */
	public @NotNull Transcript transcript(@NotNull String agent, boolean member) {
		return member ? new MemberTranscript(turns, agent, clock) : new DiscordTranscript(jda);
	}
}
