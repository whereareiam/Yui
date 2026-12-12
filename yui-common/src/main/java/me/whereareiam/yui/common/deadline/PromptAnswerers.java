package me.whereareiam.yui.common.deadline;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.deadline.prompt.AnswererCheck;
import me.whereareiam.yui.api.deadline.prompt.Answerers;
import me.whereareiam.yui.api.deadline.prompt.Prompt;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Who may answer a prompt, by its {@link Answerers}: the members it names, whom the {@link AnswererCheck} of its id
 * allows at the press, or anyone. The checks are Yui's own beans and those each started plugin registered under its
 * id; a check that is not there, its plugin stopped, allows nobody.
 */
@Component
@RequiredArgsConstructor
public class PromptAnswerers {
	private final @NotNull ObjectProvider<AnswererCheck> yuiChecks;
	private final Map<String, AnswererCheck> checks = new ConcurrentHashMap<>();

	/**
	 * Registers a check, such as a plugin's, under its id.
	 *
	 * @param id    the qualified id, such as {@code rooms:guests}
	 * @param check the check
	 * @return takes the check away again
	 * @throws IllegalArgumentException when the id is not one, or is taken
	 */
	public @NotNull AutoCloseable register(@NotNull String id, @NotNull AnswererCheck check) {
		if (!DefaultDeadlines.ID.matcher(id).matches()) throw new IllegalArgumentException("The answerer check " + id + " has no valid id");
		if (checks.putIfAbsent(id, check) != null) throw new IllegalArgumentException("The answerer check " + id + " is taken");

		return () -> checks.remove(id, check);
	}

	/**
	 * @param prompt the prompt an answer of which was pressed
	 * @param member the id of the member who pressed it
	 * @return whether they may answer it; nobody may answer a prompt without a question
	 */
	boolean allow(@NotNull Prompt prompt, long member) {
		Prompt.Question question = prompt.getQuestion();
		if (question == null) return false;

		return switch (question.getAnswerers()) {
			case Answerers.Members members -> members.getIds().contains(member);
			case Answerers.Checked checked -> check(checked.getCheck()).map(check -> check.allows(prompt, member)).orElse(false);
			case Answerers.Anyone ignored -> true;
		};
	}

	private Optional<AnswererCheck> check(String id) {
		AnswererCheck registered = checks.get(id);
		if (registered != null) return Optional.of(registered);

		return yuiChecks.orderedStream().filter(check -> check.getId().equals(id)).findFirst();
	}
}
