package me.whereareiam.yui.adapter.database.server.repository.deadline;

import me.whereareiam.yui.adapter.database.server.entity.deadline.PromptEntity;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Reads and writes the rows of {@code yui_prompts}, with their answers and reminders, for
 * {@code PromptPersistenceAdapter}.
 */
public interface PromptRepository extends JpaRepository<PromptEntity, String> {
}
