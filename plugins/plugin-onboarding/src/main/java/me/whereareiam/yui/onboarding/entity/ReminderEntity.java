package me.whereareiam.yui.onboarding.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * How many reminders a member got since the answer they last gave.
 */
@Getter
@Entity
@Table(name = "onboarding_reminders")
@NoArgsConstructor
@AllArgsConstructor
public class ReminderEntity {
	@Id
	@Column(name = "user_id")
	private Long userId;

	/**
	 * The answer the reminders count from; a later answer starts the count again.
	 */
	@Column(name = "answered_at", nullable = false)
	private Instant answeredAt;

	@Column(nullable = false)
	private int sent;
}
