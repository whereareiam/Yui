package me.whereareiam.yui.adapter.database.installation.repository;

import me.whereareiam.yui.adapter.database.installation.entity.DirectNoteEntity;
import org.jetbrains.annotations.NotNull;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;

/**
 * The rows of {@code yui_direct_notes}.
 */
public interface DirectNoteRepository extends JpaRepository<DirectNoteEntity, Long> {
	void deleteBySentAtBefore(@NotNull Instant before);
}
