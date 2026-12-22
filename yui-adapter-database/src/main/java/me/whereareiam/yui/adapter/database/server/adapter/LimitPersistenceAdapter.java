package me.whereareiam.yui.adapter.database.server.adapter;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.adapter.database.server.entity.LimitWindowEntity;
import me.whereareiam.yui.adapter.database.server.entity.LimitWindowEntity.SubjectType;
import me.whereareiam.yui.adapter.database.server.repository.LimitWindowRepository;
import me.whereareiam.yui.api.limit.Subject;
import me.whereareiam.yui.api.persistence.core.LimitPersistence;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

/**
 * Keeps the windows of stored limits in {@code yui_limits}, a subject by its type and key: a member's user id, or a
 * shared subject's name.
 */
@Service
@Transactional
@RequiredArgsConstructor
public class LimitPersistenceAdapter implements LimitPersistence {
	private final @NotNull LimitWindowRepository windows;

	@Override
	@Transactional(readOnly = true)
	public @NotNull Optional<Window> find(@NotNull String bucket, @NotNull Subject subject) {
		return windows.findById(new LimitWindowEntity.Key(bucket, type(subject), key(subject)))
				.map(row -> new Window(row.getEndsAt(), row.getTaken()));
	}

	@Override
	public void save(@NotNull String bucket, @NotNull Subject subject, @NotNull Window window) {
		windows.save(new LimitWindowEntity(bucket, type(subject), key(subject), window.getEndsAt(), window.getTaken()));
	}

	@Override
	public int prune(@NotNull Instant now) {
		return windows.deleteEnded(now);
	}

	private static SubjectType type(Subject subject) {
		return switch (subject) {
			case Subject.Member ignored -> SubjectType.MEMBER;
			case Subject.Shared ignored -> SubjectType.SHARED;
		};
	}

	private static String key(Subject subject) {
		return switch (subject) {
			case Subject.Member member -> Long.toString(member.getId());
			case Subject.Shared shared -> shared.getName();
		};
	}
}
