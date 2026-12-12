package me.whereareiam.yui.common.deadline;

import me.whereareiam.yui.api.deadline.Deadline;
import me.whereareiam.yui.api.deadline.Prompt;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static me.whereareiam.yui.common.deadline.DeadlineTestbed.NOON;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DefaultPromptsTest {
	private static final long CHANNEL = 42L;
	private static final Duration HOUR = Duration.ofHours(1);
	private static final Prompt.Reminder FIRST = new Prompt.Reminder(NOON.plus(HOUR), "Still there?", "first");
	private static final Prompt.Reminder SECOND = new Prompt.Reminder(NOON.plus(HOUR.multipliedBy(2)), "Still there?", "second");
	private static final Prompt.Question QUESTION = new Prompt.Question("Closing", "Soon",
			List.of(new Prompt.Answer("Keep open", "answered")), NOON.plus(HOUR.multipliedBy(3)));

	private final DeadlineTestbed testbed = new DeadlineTestbed();
	private final DefaultPrompts prompts = testbed.getPrompts();
	private final RecordingPromptPosts posts = testbed.getPosts();

	@BeforeEach
	void setUp() {
		testbed.getDeadlines().start();
	}

	@Test
	void ask_PostsEachReminderAtItsTimeThenTheQuestionThenRunsTheDefault() {
		prompts.ask(prompt());

		testbed.pass(HOUR);
		assertEquals(List.of(FIRST), posts.getReminders());

		testbed.pass(HOUR);
		assertEquals(List.of(FIRST, SECOND), posts.getReminders());

		testbed.pass(HOUR);
		assertEquals(List.of(QUESTION), posts.getQuestions());
		assertEquals(List.of(), testbed.getRan());

		testbed.pass(HOUR);
		assertEquals(List.of(new Deadline("rooms:idle.42", "noted", "42", NOON.plus(HOUR.multipliedBy(4)))), testbed.getRan());
		assertEquals(List.of(RecordingPromptPosts.MESSAGE), posts.getWithdrawn());
		assertFalse(prompts.isAsked("rooms:idle.42"));
	}

	@Test
	void run_AfterAGap_PostsOnlyTheLatestDueReminder() {
		prompts.ask(prompt());

		testbed.pass(HOUR.multipliedBy(2).plusMinutes(1));

		assertEquals(List.of(SECOND), posts.getReminders());
	}

	@Test
	void answered_EndsThePromptAndRunsTheAnswersAction() {
		prompts.ask(prompt());
		testbed.pass(HOUR.multipliedBy(3));

		assertTrue(prompts.answered("rooms:idle.42", 0));
		testbed.getScheduler().runDue();

		assertEquals(List.of(new Deadline("rooms:idle.42", "answered", "42", testbed.getClock().instant())), testbed.getRan());
		assertEquals(List.of(RecordingPromptPosts.MESSAGE), posts.getWithdrawn());
		testbed.pass(HOUR);
		assertEquals(1, testbed.getRan().size());
	}

	@Test
	void cancel_TakesTheQuestionBackAndNothingMoreRuns() {
		prompts.ask(prompt());
		testbed.pass(HOUR.multipliedBy(3));

		assertTrue(prompts.cancel("rooms:idle.42"));
		testbed.pass(HOUR.multipliedBy(2));

		assertEquals(List.of(RecordingPromptPosts.MESSAGE), posts.getWithdrawn());
		assertEquals(List.of(), testbed.getRan());
		assertFalse(prompts.cancel("rooms:idle.42"));
	}

	@Test
	void restart_CarriesOnWhereItWasAndPostsNothingTwice() {
		prompts.ask(prompt());
		testbed.pass(HOUR);

		DeadlineTestbed restarted = testbed.restarted();
		restarted.getDeadlines().start();
		restarted.pass(HOUR);

		assertEquals(List.of(SECOND), restarted.getPosts().getReminders());
		assertTrue(restarted.getPrompts().isAsked("rooms:idle.42"));
	}

	private static Prompt prompt() {
		return Prompt.builder()
				.key("rooms:idle.42")
				.channel(CHANNEL)
				.subject("42")
				.dueAt(NOON.plus(HOUR.multipliedBy(4)))
				.defaultAction("noted")
				.question(QUESTION)
				.reminder(FIRST)
				.reminder(SECOND)
				.build();
	}
}
