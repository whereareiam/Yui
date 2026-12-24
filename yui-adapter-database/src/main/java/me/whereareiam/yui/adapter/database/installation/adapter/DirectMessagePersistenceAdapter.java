package me.whereareiam.yui.adapter.database.installation.adapter;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.adapter.database.installation.entity.DirectMessageEntity;
import me.whereareiam.yui.adapter.database.installation.entity.DirectNoteEntity;
import me.whereareiam.yui.adapter.database.installation.repository.DirectMessageRepository;
import me.whereareiam.yui.adapter.database.installation.repository.DirectNoteRepository;
import me.whereareiam.yui.installation.api.DirectMessagePersistence;
import me.whereareiam.yui.installation.api.Installation;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Keeps in {@code yui_direct_messages} which server each direct message belongs to, and in {@code yui_direct_notes}
 * which sent each note in one.
 */
@Component
@RequiredArgsConstructor
public class DirectMessagePersistenceAdapter implements DirectMessagePersistence {
	private final @NotNull DirectMessageRepository repository;
	private final @NotNull DirectNoteRepository notes;

	@Override
	public @NotNull Map<Long, Long> load() {
		return repository.findAll().stream()
				.collect(Collectors.toMap(DirectMessageEntity::getChannelId, DirectMessageEntity::getServerId));
	}

	@Override
	public void save(long channel, long server) {
		repository.save(new DirectMessageEntity(channel, server));
	}

	@Override
	public @NotNull Optional<Long> note(long message) {
		return notes.findById(message).map(DirectNoteEntity::getServerId);
	}

	@Override
	public void saveNote(long message, long server, @NotNull Instant sentAt) {
		notes.save(new DirectNoteEntity(message, server, sentAt));
	}

	@Override
	@Transactional(Installation.TRANSACTIONS)
	public void forgetNotes(@NotNull Instant before) {
		notes.deleteBySentAtBefore(before);
	}
}
