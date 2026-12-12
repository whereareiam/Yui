package me.whereareiam.yui.adapter.database.entity.deadline;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import me.whereareiam.yui.api.deadline.prompt.Prompt;
import org.jetbrains.annotations.NotNull;

/**
 * One answer of a prompt's question, in a row of {@code yui_prompt_answers}.
 */
@Getter
@Embeddable
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PromptAnswerEmbeddable {
	@Column(nullable = false, length = 80)
	private @NotNull String label;

	@Column(nullable = false, length = 128)
	private @NotNull String action;

	/**
	 * @param answer the answer the row keeps
	 */
	public PromptAnswerEmbeddable(Prompt.@NotNull Answer answer) {
		this.label = answer.getLabel();
		this.action = answer.getAction();
	}

	/**
	 * @return the answer the row keeps
	 */
	public Prompt.@NotNull Answer toAnswer() {
		return new Prompt.Answer(label, action);
	}
}
