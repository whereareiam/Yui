package me.whereareiam.yui.adapter.database.server.entity.deadline;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import me.whereareiam.yui.adapter.database.server.entity.deadline.question.PromptQuestionEmbeddable;
import me.whereareiam.yui.api.deadline.prompt.Prompt;
import me.whereareiam.yui.api.persistence.core.deadline.PromptPersistence;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * A row of {@code yui_prompts}, with its question's answers in {@code yui_prompt_answers} and its reminders in
 * {@code yui_prompt_reminders}: one prompt that is asked, and how far it got.
 */
@Getter
@Entity
@Table(name = "yui_prompts")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PromptEntity {
	@Id
	@Column(name = "prompt_key", nullable = false, length = 64)
	private @NotNull String key;

	@Column(name = "channel_id", nullable = false)
	private long channel;

	@Column(nullable = false, length = 128)
	private @NotNull String subject;

	@Column(name = "due_at", nullable = false)
	private @NotNull Instant dueAt;

	@Column(name = "default_action", length = 128)
	private @Nullable String defaultAction;

	@Embedded
	private @Nullable PromptQuestionEmbeddable question;

	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "yui_prompt_reminders", joinColumns = @JoinColumn(name = "prompt_key"))
	@OrderColumn(name = "place")
	private @NotNull List<PromptReminderEmbeddable> reminders = new ArrayList<>();

	@Embedded
	private @NotNull PromptProgressEmbeddable progress;

	/**
	 * @param stored the prompt the row keeps
	 */
	public PromptEntity(@NotNull PromptPersistence.Stored stored) {
		Prompt prompt = stored.getPrompt();
		this.key = prompt.getKey();
		this.channel = prompt.getChannel();
		this.subject = prompt.getSubject();
		this.dueAt = prompt.getDueAt();
		this.defaultAction = prompt.getDefaultAction();

		this.question = new PromptQuestionEmbeddable(prompt.getQuestion());
		prompt.getReminders().forEach(reminder -> reminders.add(new PromptReminderEmbeddable(reminder)));
		this.progress = new PromptProgressEmbeddable(stored);
	}

	/**
	 * @return the prompt the row keeps
	 */
	public @NotNull PromptPersistence.Stored toStored() {
		Prompt prompt = Prompt.builder()
				.key(key)
				.channel(channel)
				.subject(subject)
				.dueAt(dueAt)
				.defaultAction(defaultAction)
				.question(question == null ? null : question.toQuestion())
				.reminders(reminders.stream().map(PromptReminderEmbeddable::toReminder).toList())
				.build();

		return new PromptPersistence.Stored(prompt, progress.isAsked(), progress.getMessage(), progress.getReminded());
	}
}
