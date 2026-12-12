package me.whereareiam.yui.onboarding.repository;

import me.whereareiam.yui.onboarding.entity.ReminderEntity;
import org.springframework.data.repository.Repository;

import java.util.Optional;

/**
 * The rows of {@code onboarding_reminders}, how many reminders each member got since their last answer, as
 * {@code JourneyFollowUp} reads and writes them.
 */
public interface ReminderRepository extends Repository<ReminderEntity, Long> {
	Optional<ReminderEntity> findById(Long userId);

	ReminderEntity save(ReminderEntity reminder);

	void deleteById(Long userId);
}
