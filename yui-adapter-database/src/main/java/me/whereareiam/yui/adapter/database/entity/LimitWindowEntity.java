package me.whereareiam.yui.adapter.database.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
 * A row of {@code yui_limits}: the window of a stored limit for one subject, when it ends and how many uses it
 * counted.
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
	@Column(name = "subject_id", nullable = false)
	private long subjectId;

	@Column(name = "ends_at", nullable = false)
	private @NotNull Instant endsAt;

	@Column(name = "uses", nullable = false)
	private int uses;

	/**
	 * The row's key: one window per bucket and subject.
	 */
	@Getter
	@EqualsAndHashCode
	@NoArgsConstructor
	@AllArgsConstructor
	public static class Key implements Serializable {
		private @NotNull String bucket;
		private long subjectId;
	}
}
