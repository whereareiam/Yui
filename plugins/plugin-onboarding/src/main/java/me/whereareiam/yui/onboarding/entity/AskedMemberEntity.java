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
 * A member onboarding was started for, at least once.
 */
@Getter
@Entity
@Table(name = "onboarding_asked")
@NoArgsConstructor
@AllArgsConstructor
public class AskedMemberEntity {
	@Id
	@Column(name = "user_id")
	private Long userId;

	@Column(name = "asked_at", nullable = false)
	private Instant askedAt;
}
