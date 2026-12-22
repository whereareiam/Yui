package me.whereareiam.yui.adapter.database.server.entity.deadline;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import me.whereareiam.yui.api.deadline.Deadline;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Instant;

/**
 * A row of {@code yui_deadlines}: one deadline that is set.
 */
@Getter
@Entity
@Table(name = "yui_deadlines")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DeadlineEntity {
	@Id
	@Column(name = "deadline_key", nullable = false, length = 128)
	private @NotNull String key;

	@Column(nullable = false, length = 128)
	private @NotNull String action;

	@Column(nullable = false, length = 128)
	private @NotNull String subject;

	@Column(name = "due_at", nullable = false)
	private @NotNull Instant dueAt;

	@Column
	private @Nullable Long answerer;

	@Column(length = 100)
	private @Nullable String answer;

	/**
	 * @param deadline the deadline the row keeps
	 */
	public DeadlineEntity(@NotNull Deadline deadline) {
		this.key = deadline.getKey();
		this.action = deadline.getAction();
		this.subject = deadline.getSubject();
		this.dueAt = deadline.getDueAt();
		this.answerer = deadline.getAnswerer();
		this.answer = deadline.getAnswer();
	}

	/**
	 * @return the deadline the row keeps
	 */
	public @NotNull Deadline toDeadline() {
		return new Deadline(key, action, subject, dueAt, answerer, answer);
	}
}
