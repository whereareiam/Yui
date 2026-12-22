package me.whereareiam.yui.adapter.database.server.entity.deadline;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import me.whereareiam.yui.api.deadline.prompt.Prompt;
import org.jetbrains.annotations.NotNull;

import java.time.Instant;

/**
 * One reminder of a prompt, in a row of {@code yui_prompt_reminders}.
 */
@Getter
@Embeddable
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PromptReminderEmbeddable {
	@Column(name = "remind_at", nullable = false)
	private @NotNull Instant at;

	@Column(nullable = false, length = 256)
	private @NotNull String title;

	@Column(nullable = false, length = 4000)
	private @NotNull String description;

	/**
	 * @param reminder the reminder the row keeps
	 */
	public PromptReminderEmbeddable(Prompt.@NotNull Reminder reminder) {
		this.at = reminder.getAt();
		this.title = reminder.getTitle();
		this.description = reminder.getDescription();
	}

	/**
	 * @return the reminder the row keeps
	 */
	public Prompt.@NotNull Reminder toReminder() {
		return new Prompt.Reminder(at, title, description);
	}
}
