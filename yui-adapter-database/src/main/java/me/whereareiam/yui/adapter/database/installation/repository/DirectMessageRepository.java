package me.whereareiam.yui.adapter.database.installation.repository;

import me.whereareiam.yui.adapter.database.installation.entity.DirectMessageEntity;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * The rows of {@code yui_direct_messages}.
 */
public interface DirectMessageRepository extends JpaRepository<DirectMessageEntity, Long> {
}
