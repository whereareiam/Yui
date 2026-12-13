package me.whereareiam.yui.common.deadline;

import me.whereareiam.yui.api.deadline.Deadline;
import me.whereareiam.yui.api.deadline.prompt.Answerers;
import me.whereareiam.yui.api.deadline.prompt.Prompt;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static me.whereareiam.yui.common.deadline.DeadlineTestbed.NOON;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DefaultPromptsTest {
	private static final long CHANNEL = 42L;
	private static final long MARA = 1L;
	private static final long INNA = 2L;
	private static final Duration HOUR = Duration.ofHours(1);
	private static final Prompt.Reminder FIRST = new Prompt.Reminder(NOON.plus(HOUR), "Still there?", "first");
	private static final Prompt.Reminder SECOND = new Prompt.Reminder(NOON.plus(HOUR.multipliedBy(2)), "Still there?", "second");
	private static final Prompt.Question QUESTION = new Prompt.Question("Closing", "Soon",
			List.of(Prompt.Answer.button("Keep open", "answered")), Answerers.members(List.of(MARA)), NOON.plus(HOUR.multipliedBy(3)));

	private static final Prompt.Answer PASS_TO = Prompt.Answer.menu("Pass it to…", "answered",
			List.of(Prompt.Answer.option("Tomo", "789"), Prompt.Answer.option("Ren", "790")));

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
	void answered_ByAnAnswerer_EndsThePromptAndHandsTheActionWhoAnswered() {
		prompts.ask(prompt());
		testbed.pass(HOUR.multipliedBy(3));

		assertEquals(DefaultPrompts.Press.ANSWERED, prompts.answered("rooms:idle.42", 0, null, MARA));
		testbed.getScheduler().runDue();

		assertEquals(List.of(new Deadline("rooms:idle.42", "answered", "42", testbed.getClock().instant(), MARA, null)), testbed.getRan());
		assertEquals(List.of(RecordingPromptPosts.MESSAGE), posts.getWithdrawn());
		testbed.pass(HOUR);
		assertEquals(1, testbed.getRan().size());
	}

	@Test
	void answered_InAMenu_HandsTheActionTheChosenOptionsValue() {
		prompts.ask(prompt(List.of(Prompt.Answer.button("Keep", "kept", "keep"), PASS_TO)));
		testbed.pass(HOUR.multipliedBy(3));

		assertEquals(DefaultPrompts.Press.ANSWERED, prompts.answered("rooms:idle.42", 1, 1, MARA));
		testbed.getScheduler().runDue();

		assertEquals(List.of(new Deadline("rooms:idle.42", "answered", "42", testbed.getClock().instant(), MARA, "790")), testbed.getRan());
	}

	@Test
	void answered_WithAnOptionTheAnswerHasNot_ChangesNothing() {
		prompts.ask(prompt(List.of(Prompt.Answer.button("Keep", "kept", "keep"), PASS_TO)));
		testbed.pass(HOUR.multipliedBy(3));

		assertEquals(DefaultPrompts.Press.ENDED, prompts.answered("rooms:idle.42", 1, 2, MARA));
		assertEquals(DefaultPrompts.Press.ENDED, prompts.answered("rooms:idle.42", 0, 0, MARA));
		assertEquals(DefaultPrompts.Press.ENDED, prompts.answered("rooms:idle.42", 1, null, MARA));
		assertTrue(prompts.isAsked("rooms:idle.42"));
	}

	@Test
	void ask_WithMoreAnswersThanFiveRowsHold_IsRefused() {
		Prompt prompt = prompt(List.of(PASS_TO, PASS_TO, PASS_TO, PASS_TO, PASS_TO, Prompt.Answer.button("Keep", "kept")));

		assertThrows(IllegalArgumentException.class, () -> prompts.ask(prompt));
	}

	@Test
	void answered_BySomeoneElse_IsRefusedAndThePromptCarriesOn() {
		prompts.ask(prompt());
		testbed.pass(HOUR.multipliedBy(3));

		assertEquals(DefaultPrompts.Press.REFUSED, prompts.answered("rooms:idle.42", 0, null, INNA));
		testbed.getScheduler().runDue();

		assertEquals(List.of(), testbed.getRan());
		assertEquals(List.of(), posts.getWithdrawn());
		assertTrue(prompts.isAsked("rooms:idle.42"));
	}

	@Test
	void answered_WithACheck_AsksItAtThePress() {
		prompts.ask(prompt(Answerers.check("guests")));
		testbed.pass(HOUR.multipliedBy(3));

		assertEquals(DefaultPrompts.Press.REFUSED, prompts.answered("rooms:idle.42", 0, null, INNA));

		testbed.getGuests().add(INNA);
		assertEquals(DefaultPrompts.Press.ANSWERED, prompts.answered("rooms:idle.42", 0, null, INNA));
		testbed.getScheduler().runDue();
		assertEquals(INNA, testbed.getRan().getFirst().getAnswerer());
	}

	@Test
	void answered_WithACheckThatIsNotThere_RefusesEveryone() {
		prompts.ask(prompt(Answerers.check("rooms:gone")));
		testbed.pass(HOUR.multipliedBy(3));

		assertEquals(DefaultPrompts.Press.REFUSED, prompts.answered("rooms:idle.42", 0, null, MARA));
	}

	@Test
	void answered_ByAnyone_WhenTheQuestionSaysSo() {
		prompts.ask(prompt(Answerers.anyone()));
		testbed.pass(HOUR.multipliedBy(3));

		assertEquals(DefaultPrompts.Press.ANSWERED, prompts.answered("rooms:idle.42", 0, null, INNA));
	}

	@Test
	void answered_AfterItEnded_ChangesNothing() {
		prompts.ask(prompt());
		testbed.pass(HOUR.multipliedBy(4));

		assertEquals(DefaultPrompts.Press.ENDED, prompts.answered("rooms:idle.42", 0, null, MARA));
		assertEquals(1, testbed.getRan().size());
		assertNull(testbed.getRan().getFirst().getAnswerer());
	}

	@Test
	void restart_KeepsWhoMayAnswer() {
		prompts.ask(prompt());
		testbed.pass(HOUR.multipliedBy(3));

		DeadlineTestbed restarted = testbed.restarted();
		restarted.getDeadlines().start();

		assertEquals(DefaultPrompts.Press.REFUSED, restarted.getPrompts().answered("rooms:idle.42", 0, null, INNA));
		assertEquals(DefaultPrompts.Press.ANSWERED, restarted.getPrompts().answered("rooms:idle.42", 0, null, MARA));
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
		return prompt(QUESTION.getAnswerers());
	}

	private static Prompt prompt(Answerers answerers) {
		return prompt(QUESTION.getAnswers(), answerers);
	}

	private static Prompt prompt(List<Prompt.Answer> answers) {
		return prompt(answers, QUESTION.getAnswerers());
	}

	private static Prompt prompt(List<Prompt.Answer> answers, Answerers answerers) {
		Prompt.Question question =
				new Prompt.Question(QUESTION.getTitle(), QUESTION.getDescription(), answers, answerers, QUESTION.getAsksAt());

		return Prompt.builder()
				.key("rooms:idle.42")
				.channel(CHANNEL)
				.subject("42")
				.dueAt(NOON.plus(HOUR.multipliedBy(4)))
				.defaultAction("noted")
				.question(question)
				.reminder(FIRST)
				.reminder(SECOND)
				.build();
	}
}
