package me.whereareiam.yui.api.deadline.prompt;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.deadline.PluginDeadlines;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A plugin's {@link Prompts}: every key, action and {@link AnswererCheck} it names without an id is qualified with the
 * plugin's ({@code tickets:close}), as its {@link PluginDeadlines} does.
 */
@RequiredArgsConstructor
public class PluginPrompts implements Prompts {
	private final @NotNull PluginDeadlines ids;
	private final @NotNull Prompts delegate;

	@Override
	public void ask(@NotNull Prompt prompt) {
		String action = prompt.getDefaultAction();

		delegate.ask(prompt.toBuilder()
				.key(ids.qualify(prompt.getKey()))
				.defaultAction(action == null ? null : ids.qualify(action))
				.question(question(prompt.getQuestion()))
				.build());
	}

	@Override
	public boolean cancel(@NotNull String key) {
		return delegate.cancel(ids.qualify(key));
	}

	@Override
	public boolean isAsked(@NotNull String key) {
		return delegate.isAsked(ids.qualify(key));
	}

	private Prompt.@Nullable Question question(Prompt.@Nullable Question question) {
		if (question == null) return null;

		List<Prompt.Answer> answers = question.getAnswers().stream()
				.map(this::answer)
				.toList();

		return new Prompt.Question(question.getTitle(), question.getDescription(), answers, answerers(question.getAnswerers()),
				question.getAsksAt());
	}

	private Prompt.@NotNull Answer answer(Prompt.@NotNull Answer answer) {
		return switch (answer) {
			case Prompt.Answer.Button button ->
					new Prompt.Answer.Button(button.getLabel(), ids.qualify(button.getAction()), button.getValue());
			case Prompt.Answer.Menu menu -> new Prompt.Answer.Menu(menu.getPlaceholder(), ids.qualify(menu.getAction()), menu.getOptions());
		};
	}

	private @NotNull Answerers answerers(@NotNull Answerers answerers) {
		if (answerers instanceof Answerers.Checked checked) return Answerers.check(ids.qualify(checked.getCheck()));

		return answerers;
	}
}
