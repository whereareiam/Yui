package me.whereareiam.yui.adapter.database.adapter;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.adapter.database.entity.LimitWindowEntity;
import me.whereareiam.yui.adapter.database.repository.LimitWindowRepository;
import me.whereareiam.yui.api.persistence.core.LimitPersistence;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

/**
 * Keeps the windows of stored limits in {@code yui_limits}.
 */
@Service
@Transactional
@RequiredArgsConstructor
public class LimitPersistenceAdapter implements LimitPersistence {
	private final @NotNull LimitWindowRepository windows;

	@Override
	@Transactional(readOnly = true)
	public @NotNull Optional<Window> find(@NotNull String bucket, long subject) {
		return windows.findById(new LimitWindowEntity.Key(bucket, subject))
				.map(row -> new Window(row.getEndsAt(), row.getUses()));
	}

	@Override
	public void save(@NotNull String bucket, long subject, @NotNull Window window) {
		windows.save(new LimitWindowEntity(bucket, subject, window.getEndsAt(), window.getUses()));
	}

	@Override
	public int prune(@NotNull Instant now) {
		return windows.deleteEnded(now);
	}
}
