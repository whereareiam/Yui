package me.whereareiam.yui.onboarding.repository;

import me.whereareiam.yui.onboarding.entity.ReminderEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * {@code onboarding_reminders} in memory, for tests of the follow-up.
 */
public final class InMemoryReminderRepository implements ReminderRepository {
	private final Map<Long, ReminderEntity> rows = new HashMap<>();

	@Override
	public Optional<ReminderEntity> findById(Long userId) {
		return Optional.ofNullable(rows.get(userId));
	}

	@Override
	public ReminderEntity save(ReminderEntity reminder) {
		rows.put(reminder.getUserId(), reminder);

		return reminder;
	}

	@Override
	public void deleteById(Long userId) {
		rows.remove(userId);
	}
}
