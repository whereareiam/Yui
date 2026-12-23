package me.whereareiam.yui.assistant.conversation;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.assistant.conversation.model.Outcome;
import me.whereareiam.yui.assistant.conversation.model.Played;
import me.whereareiam.yui.assistant.conversation.model.config.Conversation;
import me.whereareiam.yui.assistant.conversation.model.config.Rules;
import me.whereareiam.yui.assistant.conversation.spending.Budget;
import me.whereareiam.yui.assistant.conversation.stage.Stage;
import org.jetbrains.annotations.NotNull;

import java.io.PrintStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Plays conversations with a server's agents and writes down what was said, what is not as expected, and the tokens spent.
 */
@RequiredArgsConstructor
public final class ConversationRun {
	private static final int AT_ONCE = 4;

	private final @NotNull Stage stage;
	private final @NotNull Rules rules;
	private final @NotNull Budget budget;
	private final @NotNull PrintStream out;

	/**
	 * Plays conversations, a few at once, and prints each once it and those before it ended.
	 *
	 * @param conversations the conversations, by name
	 * @param times         how often each is played
	 * @return whether everything was played and is as expected
	 * @throws Exception when a conversation could not be set up
	 */
	public boolean play(@NotNull Map<String, Conversation> conversations, int times) throws Exception {
		List<Outcome> outcomes = new ArrayList<>();
		try (ExecutorService players = Executors.newFixedThreadPool(AT_ONCE)) {
			Map<String, Future<Outcome>> playing = new LinkedHashMap<>();
			conversations.forEach((name, conversation) -> {
				for (int time = 1; time <= times; time++)
					playing.put(times == 1 ? name : name + " #" + time, players.submit(() -> play(conversation)));
			});

			for (Map.Entry<String, Future<Outcome>> played : playing.entrySet()) {
				Outcome outcome = played.getValue().get();
				print(played.getKey(), outcome);
				outcomes.add(outcome);
			}
		}

		return sumUp(outcomes);
	}

	private Outcome play(Conversation conversation) {
		List<Played> played = stage.scene(conversation, rules).play(budget::isSpent);

		return new Outcome(conversation, played, budget.isSpent());
	}

	private void print(String name, Outcome outcome) {
		out.println("\n== " + name + " [" + outcome.verdict(rules) + "]");
		outcome.getConversation().getBefore().forEach(said -> out.println("   . " + said));
		for (Played played : outcome.getPlayed()) {
			out.println("   " + played.getLine().getBy() + ": " + played.getLine().getSays());
			played.getSaid().forEach(said -> out.println("   > " + said.replace("\n", "\n     ")));
			if (played.getSaid().isEmpty()) out.println("   > (silent)");
			if (!played.getReactions().isEmpty()) out.println("   > (reacts " + String.join(" ", played.getReactions()) + ")");
			played.problems(rules).forEach(problem -> out.println("   !! " + problem));
		}
	}

	private boolean sumUp(List<Outcome> outcomes) {
		List<String> problems = new ArrayList<>();
		long failed = outcomes.stream().filter(outcome -> outcome.verdict(rules) == Outcome.Verdict.FAILED).count();
		long unfinished = outcomes.stream().filter(outcome -> outcome.verdict(rules) == Outcome.Verdict.UNFINISHED).count();
		if (failed > 0) problems.add(failed + " are not as expected");
		if (unfinished > 0) problems.add(unfinished + " were not played to the end, since the tokens were spent");
		problems.addAll(tooOften(outcomes));

		budget.failures().forEach(failure -> problems.add("a request failed: " + failure));

		out.println("\n" + outcomes.size() + " conversations" + (problems.isEmpty() ? ", all as expected" : ""));
		problems.forEach(problem -> out.println("!! " + problem));
		out.println("Spent " + budget);

		return problems.isEmpty();
	}

	private List<String> tooOften(List<Outcome> outcomes) {
		List<Played> answers = outcomes.stream()
				.flatMap(outcome -> outcome.getPlayed().stream())
				.filter(played -> !played.getSaid().isEmpty())
				.toList();

		List<String> problems = new ArrayList<>();
		rules.getRarely().forEach((pattern, share) -> {
			long holding = answers.stream().filter(answer -> answer.holds(pattern)).count();
			out.println("\n" + holding + " of " + answers.size() + " answers hold " + pattern);
			// One answer among a few says nothing about how often she writes it.
			if (holding > Math.max(1, share * answers.size())) problems.add(pattern + " stands in more than " + share + " of the answers");
		});

		return problems;
	}
}
