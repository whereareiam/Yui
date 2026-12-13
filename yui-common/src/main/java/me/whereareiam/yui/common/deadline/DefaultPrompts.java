package me.whereareiam.yui.common.deadline;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.deadline.Deadline;
import me.whereareiam.yui.api.deadline.DeadlineAction;
import me.whereareiam.yui.api.deadline.Deadlines;
import me.whereareiam.yui.api.deadline.prompt.Prompt;
import me.whereareiam.yui.api.deadline.prompt.Prompts;
import me.whereareiam.yui.api.persistence.core.deadline.PromptPersistence;
import me.whereareiam.yui.api.persistence.core.deadline.PromptPersistence.Stored;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Yui's {@link Prompts}: each prompt is kept in memory and, where Yui has a database, in {@code yui_prompts}, with how
 * far it got, and walks its time line on one deadline of its key: the reminders, the question, then the default
 * answer. Only its answerers may answer. An answer or the default answer runs its action as a deadline that passes at
 * once, which names who answered and what they chose, so an action of a stopped plugin waits for it and still learns
 * both.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DefaultPrompts implements Prompts, DeadlineAction {
	/**
	 * The action of a prompt's own deadline, which takes its next step.
	 */
	static final String STEP = "prompt";

	private final @NotNull ObjectProvider<PromptPersistence> persistence;
	private final @NotNull Deadlines deadlines;
	private final @NotNull PromptPosts posts;
	private final @NotNull PromptAnswerers answerers;
	private final @NotNull Clock clock;
	private final Map<String, Stored> asked = new HashMap<>();

	/**
	 * Reads the prompts kept in the database, as Yui starts.
	 */
	@PostConstruct
	public synchronized void load() {
		PromptPersistence kept = persistence.getIfAvailable();
		if (kept != null) kept.all().forEach(stored -> asked.put(stored.getPrompt().getKey(), stored));
	}

	@Override
	public @NotNull String getId() {
		return STEP;
	}

	@Override
	public synchronized void ask(@NotNull Prompt prompt) {
		Prompt.Question question = prompt.getQuestion();
		if (question != null && question.getAnswerers() == null) throw new IllegalArgumentException(prompt.getKey() + " has no answerers");
		if (question != null && PromptPosts.rows(question.getAnswers()).size() > PromptPosts.MOST_ROWS)
			throw new IllegalArgumentException(prompt.getKey() + " has more answers than " + PromptPosts.MOST_ROWS + " rows hold");

		end(prompt.getKey());

		Stored stored = new Stored(prompt, question == null, null, 0);
		keep(stored);
		deadlines.set(new Deadline(prompt.getKey(), STEP, prompt.getKey(), next(stored)));
	}

	@Override
	public synchronized boolean cancel(@NotNull String key) {
		if (end(key) == null) return false;

		deadlines.cancel(key);

		return true;
	}

	@Override
	public synchronized boolean isAsked(@NotNull String key) {
		return asked.containsKey(key);
	}

	/**
	 * The prompt's deadline passed: it takes its next step.
	 */
	@Override
	public synchronized void run(@NotNull Deadline deadline) {
		Stored stored = asked.get(deadline.getSubject());
		if (stored == null) return;

		Prompt prompt = stored.getPrompt();
		Instant now = clock.instant();
		Stored reminded = remind(stored, now);
		if (!now.isBefore(prompt.getDueAt())) {
			lapse(reminded);
			return;
		}

		boolean asks = asks(reminded, now);
		Stored next = asks ? reminded.withAsked(true) : reminded;
		keep(next);
		deadlines.set(new Deadline(prompt.getKey(), STEP, prompt.getKey(), next(next)));

		Prompt.Question question = prompt.getQuestion();
		if (asks && question != null) posts.question(prompt, question).thenAccept(message -> posted(prompt, message));
	}

	/**
	 * Someone chose an answer: when they are among its answerers, the prompt ends and the answer's action runs with them
	 * as its answerer and the value they chose.
	 *
	 * @param key    the prompt's key
	 * @param answer the answer's place among the answers
	 * @param option the chosen option's place in a menu answer; null for a button
	 * @param member the id of the member who chose it
	 * @return what came of it
	 */
	synchronized @NotNull Press answered(@NotNull String key, int answer, @Nullable Integer option, long member) {
		Stored stored = asked.get(key);
		Prompt.Question question = stored == null ? null : stored.getPrompt().getQuestion();
		if (question == null || answer < 0 || answer >= question.getAnswers().size()) return Press.ENDED;

		String value;
		switch (question.getAnswers().get(answer)) {
			case Prompt.Answer.Button button when option == null -> value = button.getValue();
			case Prompt.Answer.Menu menu when option != null && option >= 0 && option < menu.getOptions().size() ->
					value = menu.getOptions().get(option).getValue();
			default -> {
				return Press.ENDED;
			}
		}
		if (!answerers.allow(stored.getPrompt(), member)) return Press.REFUSED;

		end(key);
		String action = question.getAnswers().get(answer).getAction();
		deadlines.set(new Deadline(key, action, stored.getPrompt().getSubject(), clock.instant(), member, value));

		return Press.ANSWERED;
	}

	// Nobody answered in time: the prompt ends and its default action runs.
	private void lapse(Stored stored) {
		Prompt prompt = stored.getPrompt();
		end(prompt.getKey());
		log.debug("[Prompts] Nobody answered {}", prompt.getKey());

		String action = prompt.getDefaultAction();
		if (action != null) deadlines.set(new Deadline(prompt.getKey(), action, prompt.getSubject(), prompt.getDueAt()));
	}

	// Posts the latest reminder that is due, and counts every due one as posted, so none comes late after a restart.
	private Stored remind(Stored stored, Instant now) {
		Prompt prompt = stored.getPrompt();
		List<Prompt.Reminder> reminders = prompt.getReminders();
		int reminded = stored.getReminded();
		while (reminded < reminders.size() && !reminders.get(reminded).getAt().isAfter(now)) reminded++;
		if (reminded == stored.getReminded()) return stored;

		posts.reminder(prompt, reminders.get(reminded - 1));

		return stored.withReminded(reminded);
	}

	// Whether its question is to be posted now.
	private static boolean asks(Stored stored, Instant now) {
		Prompt.Question question = stored.getPrompt().getQuestion();

		return !stored.isAsked() && question != null && !asksAt(question, now).isAfter(now);
	}

	// The question is posted: kept with its prompt, or taken back when the prompt ended meanwhile.
	private synchronized void posted(Prompt prompt, @Nullable Long message) {
		if (message == null) return;

		Stored current = asked.get(prompt.getKey());
		if (current == null || current.getPrompt() != prompt) {
			posts.withdraw(prompt.getChannel(), message);
			return;
		}

		keep(current.withMessage(message));
	}

	// When the prompt's next step is due: a reminder, its question, or its default answer.
	private Instant next(Stored stored) {
		Prompt prompt = stored.getPrompt();
		Instant next = prompt.getDueAt();
		Prompt.Question question = prompt.getQuestion();
		if (!stored.isAsked() && question != null) next = earlier(next, asksAt(question, clock.instant()));
		List<Prompt.Reminder> reminders = prompt.getReminders();
		if (stored.getReminded() < reminders.size()) next = earlier(next, reminders.get(stored.getReminded()).getAt());

		return next;
	}

	private @Nullable Stored end(String key) {
		Stored stored = asked.remove(key);
		if (stored == null) return null;

		Long message = stored.getMessage();
		if (message != null) posts.withdraw(stored.getPrompt().getChannel(), message);

		PromptPersistence kept = persistence.getIfAvailable();
		if (kept != null) kept.remove(key);

		return stored;
	}

	private void keep(Stored stored) {
		asked.put(stored.getPrompt().getKey(), stored);

		PromptPersistence kept = persistence.getIfAvailable();
		if (kept != null) kept.save(stored);
	}

	private static Instant asksAt(Prompt.Question question, Instant now) {
		Instant asksAt = question.getAsksAt();

		return asksAt == null ? now : asksAt;
	}

	private static Instant earlier(Instant one, Instant other) {
		return one.isBefore(other) ? one : other;
	}

	/**
	 * What came of pressing an answer.
	 */
	enum Press {
		/**
		 * The prompt ended, and the answer's action runs.
		 */
		ANSWERED,

		/**
		 * The member is not among its answerers: they read Yui's refusal, and the prompt carries on.
		 */
		REFUSED,

		/**
		 * The prompt ended already, or has no such answer: nothing changes.
		 */
		ENDED
	}
}
