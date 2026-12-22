package me.whereareiam.yui.adapter.database.server.entity.deadline.question;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Embedded;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import me.whereareiam.yui.api.deadline.prompt.Prompt;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * A prompt's question in its row of {@code yui_prompts}, with its answers in {@code yui_prompt_answers}, the options
 * of its menus in {@code yui_prompt_answer_options}, and who may answer; its columns are empty when the prompt has none.
 */
@Getter
@Embeddable
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PromptQuestionEmbeddable {
	@Column(name = "question_title", length = 256)
	private @Nullable String title;

	@Column(name = "question_description", length = 4000)
	private @Nullable String description;

	@Column(name = "question_asks_at")
	private @Nullable Instant asksAt;

	@Embedded
	private @NotNull PromptAnswerersEmbeddable answerers = new PromptAnswerersEmbeddable();

	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "yui_prompt_answers", joinColumns = @JoinColumn(name = "prompt_key"))
	@OrderColumn(name = "place")
	private @NotNull List<PromptAnswerEmbeddable> answers = new ArrayList<>();

	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "yui_prompt_answer_options", joinColumns = @JoinColumn(name = "prompt_key"))
	private @NotNull List<PromptOptionEmbeddable> options = new ArrayList<>();

	/**
	 * @param question the question the row keeps, or null for none
	 */
	public PromptQuestionEmbeddable(Prompt.@Nullable Question question) {
		if (question == null) return;

		this.title = question.getTitle();
		this.description = question.getDescription();
		this.asksAt = question.getAsksAt();
		this.answerers = new PromptAnswerersEmbeddable(question.getAnswerers());
		List<Prompt.Answer> kept = question.getAnswers();
		for (int answer = 0; answer < kept.size(); answer++) {
			answers.add(new PromptAnswerEmbeddable(kept.get(answer)));
			if (!(kept.get(answer) instanceof Prompt.Answer.Menu menu)) continue;

			for (int place = 0; place < menu.getOptions().size(); place++)
				options.add(new PromptOptionEmbeddable(answer, place, menu.getOptions().get(place)));
		}
	}

	/**
	 * @return the question the row keeps, or null when it keeps none
	 */
	public Prompt.@Nullable Question toQuestion() {
		if (title == null || description == null) return null;

		List<Prompt.Answer> kept = new ArrayList<>();
		for (int answer = 0; answer < answers.size(); answer++) kept.add(answers.get(answer).toAnswer(options(answer)));

		return new Prompt.Question(title, description, kept, answerers.toAnswerers(), asksAt);
	}

	private List<Prompt.Answer.Option> options(int answer) {
		return options.stream()
				.filter(option -> option.getAnswer() == answer)
				.sorted(Comparator.comparingInt(PromptOptionEmbeddable::getPlace))
				.map(PromptOptionEmbeddable::toOption)
				.toList();
	}
}
