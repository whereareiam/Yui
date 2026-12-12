package me.whereareiam.yui.adapter.database.repository;

import me.whereareiam.yui.adapter.database.entity.conversation.ConversationEntity;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Reads and writes the rows of {@code yui_conversations} and their members for {@code ConversationPersistenceAdapter}.
 */
public interface ConversationRepository extends JpaRepository<ConversationEntity, Long> {
}
