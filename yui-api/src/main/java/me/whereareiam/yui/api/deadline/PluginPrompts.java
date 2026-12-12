package me.whereareiam.yui.api.deadline;

import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A plugin's {@link Prompts}: every key and action it names without an id is qualified with the plugin's
 * ({@code tickets:close}), as its {@link PluginDeadlines} does.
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

		return new Prompt.Question(question.getTitle(), question.getDescription(), question.getAnswers().stream()
				.map(answer -> new Prompt.Answer(answer.getLabel(), ids.qualify(answer.getAction())))
				.toList(), question.getAsksAt());
	}
}
