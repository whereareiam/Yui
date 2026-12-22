package me.whereareiam.yui.adapter.database.server.repository.deadline;

import me.whereareiam.yui.adapter.database.server.entity.deadline.DeadlineEntity;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Reads and writes the rows of {@code yui_deadlines} for {@code DeadlinePersistenceAdapter}.
 */
public interface DeadlineRepository extends JpaRepository<DeadlineEntity, String> {
}
