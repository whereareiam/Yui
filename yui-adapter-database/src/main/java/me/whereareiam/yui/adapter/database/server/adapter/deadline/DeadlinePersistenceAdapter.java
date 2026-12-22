package me.whereareiam.yui.adapter.database.server.adapter.deadline;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.adapter.database.server.entity.deadline.DeadlineEntity;
import me.whereareiam.yui.adapter.database.server.repository.deadline.DeadlineRepository;
import me.whereareiam.yui.api.deadline.Deadline;
import me.whereareiam.yui.api.persistence.core.deadline.DeadlinePersistence;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Keeps the deadlines that are set in {@code yui_deadlines}.
 */
@Service
@Transactional
@RequiredArgsConstructor
public class DeadlinePersistenceAdapter implements DeadlinePersistence {
	private final @NotNull DeadlineRepository deadlines;

	@Override
	public void save(@NotNull Deadline deadline) {
		deadlines.save(new DeadlineEntity(deadline));
	}

	@Override
	public void remove(@NotNull String key) {
		deadlines.deleteById(key);
	}

	@Override
	@Transactional(readOnly = true)
	public @NotNull List<Deadline> all() {
		return deadlines.findAll().stream().map(DeadlineEntity::toDeadline).toList();
	}
}
