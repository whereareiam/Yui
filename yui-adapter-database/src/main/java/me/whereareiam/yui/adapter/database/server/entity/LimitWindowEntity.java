package me.whereareiam.yui.adapter.database.server.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jetbrains.annotations.NotNull;

import java.io.Serializable;
import java.time.Instant;

/**
 * A row of {@code yui_limits}: the window of a stored limit for one subject, when it ends and how much was taken of
 * it. A subject is kept by its type and its key: a member's user id, or a shared subject's name.
 */
@Getter
@Entity
@AllArgsConstructor
@IdClass(LimitWindowEntity.Key.class)
@Table(name = "yui_limits")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LimitWindowEntity {
	@Id
	@Column(name = "bucket", nullable = false, length = 128)
	private @NotNull String bucket;

	@Id
	@Enumerated(EnumType.STRING)
	@Column(name = "subject_type", nullable = false, length = 16)
	private @NotNull SubjectType subjectType;

	@Id
	@Column(name = "subject_key", nullable = false, length = 128)
	private @NotNull String subjectKey;

	@Column(name = "ends_at", nullable = false)
	private @NotNull Instant endsAt;

	@Column(name = "taken", nullable = false)
	private long taken;

	/**
	 * What a row's subject is.
	 */
	public enum SubjectType {
		/**
		 * A member, keyed by their user id.
		 */
		MEMBER,
		/**
		 * A subject everyone shares, keyed by its name.
		 */
		SHARED
	}

	/**
	 * The row's key: one window per bucket and subject.
	 */
	@Getter
	@EqualsAndHashCode
	@NoArgsConstructor
	@AllArgsConstructor
	public static class Key implements Serializable {
		private @NotNull String bucket;
		private @NotNull SubjectType subjectType;
		private @NotNull String subjectKey;
	}
}
