package me.whereareiam.yui.adapter.database.server.repository;

import me.whereareiam.yui.adapter.database.server.entity.PanelMessageEntity;
import org.jetbrains.annotations.NotNull;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Reads and writes the rows of {@code yui_panel_messages} for {@code PanelPersistenceAdapter}.
 */
public interface PanelMessageRepository extends JpaRepository<PanelMessageEntity, String> {
	@NotNull Optional<PanelMessageEntity> findByMessageId(long messageId);
}
