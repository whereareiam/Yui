package me.whereareiam.yui.adapter.database.server.entity.deadline.question;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import me.whereareiam.yui.api.deadline.prompt.Prompt;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * One answer of a prompt's question, in a row of {@code yui_prompt_answers}: a button with its label and value, or a
 * menu with its placeholder in {@code label}, whose options are rows of {@code yui_prompt_answer_options}.
 */
@Getter
@Embeddable
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PromptAnswerEmbeddable {
	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 8)
	private @NotNull Kind kind;

	@Column(nullable = false, length = 80)
	private @NotNull String label;

	@Column(nullable = false, length = 128)
	private @NotNull String action;

	@Column(name = "answer_value", length = 100)
	private @Nullable String value;

	/**
	 * @param answer the answer the row keeps; a menu's options are kept apart
	 */
	public PromptAnswerEmbeddable(Prompt.@NotNull Answer answer) {
		this.action = answer.getAction();
		switch (answer) {
			case Prompt.Answer.Button button -> {
				kind = Kind.BUTTON;
				label = button.getLabel();
				value = button.getValue();
			}
			case Prompt.Answer.Menu menu -> {
				kind = Kind.MENU;
				label = menu.getPlaceholder();
			}
		}
	}

	/**
	 * @param options a menu's options, as they are kept apart; none for a button
	 * @return the answer the row keeps
	 */
	public Prompt.@NotNull Answer toAnswer(@NotNull List<Prompt.Answer.Option> options) {
		return switch (kind) {
			case BUTTON -> new Prompt.Answer.Button(label, action, value);
			case MENU -> Prompt.Answer.menu(label, action, options);
		};
	}

	/**
	 * Which of {@link Prompt.Answer} a row keeps, as its {@code kind} column spells it.
	 */
	enum Kind {
		BUTTON,
		MENU
	}
}
