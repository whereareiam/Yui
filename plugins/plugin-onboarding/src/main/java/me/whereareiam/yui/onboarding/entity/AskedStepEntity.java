package me.whereareiam.yui.onboarding.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.Instant;

/**
 * A step of onboarding a member was asked, in their onboarding or asked again later, whether a journey that asks it
 * again runs now, and, for the welcome step, whether their onboarding began as one of an earlier member.
 */
@Getter
@Entity
@Table(name = "onboarding_asked_steps")
@IdClass(AskedStepEntity.Key.class)
@NoArgsConstructor
@AllArgsConstructor
public class AskedStepEntity {
	@Id
	@Column(name = "user_id")
	private Long userId;

	@Id
	@Column(length = 64)
	private String step;

	@Column(name = "asked_at", nullable = false)
	private Instant askedAt;

	/**
	 * Whether the member's running onboarding asks the step again, so that the journey rebuilt after a restart asks it.
	 */
	@Column(name = "running", nullable = false)
	private boolean running;

	/**
	 * Whether the member was asked it as an earlier member, there before Yui asked them to onboard.
	 */
	@Column(name = "earlier", nullable = false)
	private boolean earlier;

	@Getter
	@EqualsAndHashCode
	@NoArgsConstructor
	@AllArgsConstructor
	public static class Key implements Serializable {
		private Long userId;
		private String step;
	}
}
