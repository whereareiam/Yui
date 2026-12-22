package me.whereareiam.yui.adapter.database.server.entity.deadline.question;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import me.whereareiam.yui.api.deadline.prompt.Prompt;
import org.jetbrains.annotations.NotNull;

/**
 * One option of a menu answer of a prompt's question, in a row of {@code yui_prompt_answer_options}, by the places of
 * its answer and of itself in the menu.
 */
@Getter
@Embeddable
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PromptOptionEmbeddable {
	@Column(name = "answer_place", nullable = false)
	private int answer;

	@Column(nullable = false)
	private int place;

	@Column(nullable = false, length = 100)
	private @NotNull String label;

	@Column(name = "option_value", nullable = false, length = 100)
	private @NotNull String value;

	/**
	 * @param answer the place of its menu among the answers
	 * @param place  its place in the menu
	 * @param option the option the row keeps
	 */
	public PromptOptionEmbeddable(int answer, int place, Prompt.Answer.@NotNull Option option) {
		this.answer = answer;
		this.place = place;
		this.label = option.getLabel();
		this.value = option.getValue();
	}

	/**
	 * @return the option the row keeps
	 */
	public Prompt.Answer.@NotNull Option toOption() {
		return Prompt.Answer.option(label, value);
	}
}
