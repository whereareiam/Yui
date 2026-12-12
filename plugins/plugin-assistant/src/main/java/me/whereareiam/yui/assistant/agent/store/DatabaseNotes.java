package me.whereareiam.yui.assistant.agent.store;

import lombok.RequiredArgsConstructor;
import me.whereareiam.parley.feature.memory.NoteStore;
import me.whereareiam.parley.feature.memory.model.Note;
import me.whereareiam.yui.assistant.entity.NoteEntity;
import me.whereareiam.yui.assistant.repository.NoteRepository;
import org.jetbrains.annotations.NotNull;
import org.springframework.data.domain.Limit;

import java.util.List;
import java.util.Objects;

/**
 * The notes one agent keeps about members, in the table {@code assistant_notes}.
 */
@RequiredArgsConstructor
public final class DatabaseNotes implements NoteStore {
	private final @NotNull NoteRepository repository;
	private final @NotNull String agent;

	@Override
	public @NotNull List<Note> notes(@NotNull String speakerId, int limit) {
		List<NoteEntity> latest = repository.findByAgentAndMemberIdOrderByIdDesc(agent, speakerId, Limit.of(limit));

		return latest.reversed().stream()
				.map(note -> new Note(Objects.requireNonNull(note.getNote()), Objects.requireNonNull(note.getWrittenAt())))
				.toList();
	}

	@Override
	public void add(@NotNull String speakerId, @NotNull Note note) {
		repository.save(new NoteEntity(agent, speakerId, note.getText(), note.getAt()));
	}
}
