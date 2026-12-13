package me.whereareiam.yui.common.deadline;

import me.whereareiam.yui.api.deadline.prompt.Answerers;
import me.whereareiam.yui.api.deadline.prompt.Prompt;
import me.whereareiam.yui.api.message.RecordingReplies;
import me.whereareiam.yui.api.service.IdleInteractionService;
import me.whereareiam.yui.common.service.interaction.ComponentAccess;
import me.whereareiam.yui.common.service.interaction.ComponentBindings;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static me.whereareiam.yui.common.deadline.DeadlineTestbed.NOON;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * A press of a prompt's answer: one of its answerers answers it, anyone else reads Yui's one refusal.
 */
class PromptAnswersTest {
	private static final long MARA = 1L;
	private static final long INNA = 2L;

	private final DeadlineTestbed testbed = new DeadlineTestbed();
	private final RecordingReplies replies = new RecordingReplies();
	private final PromptAnswers answers = new PromptAnswers(new IdleInteractionService(), testbed.getPrompts(),
			new ComponentAccess(new ComponentBindings(), replies));

	@BeforeEach
	void setUp() {
		testbed.getDeadlines().start();
		testbed.getPrompts().ask(Prompt.builder()
				.key("rooms:idle.42")
				.channel(42L)
				.subject("42")
				.dueAt(NOON.plus(Duration.ofHours(1)))
				.question(new Prompt.Question("Closing", "Soon", List.of(Prompt.Answer.button("Keep open", "answered")),
						Answerers.members(List.of(MARA)), null))
				.build());
		testbed.getScheduler().runDue();
	}

	@Test
	void aPressByAnAnswerer_AnswersIt() {
		ButtonInteractionEvent event = pressedBy(MARA);

		answers.onAnswer(event);
		testbed.getScheduler().runDue();

		verify(event).deferEdit();
		assertEquals(List.of(), replies.recorded());
		assertEquals(List.of(MARA), testbed.getRan().stream().map(deadline -> deadline.getAnswerer()).toList());
		assertFalse(testbed.getPrompts().isAsked("rooms:idle.42"));
	}

	@Test
	void aPressBySomeoneElse_IsRefused() {
		ButtonInteractionEvent event = pressedBy(INNA);

		answers.onAnswer(event);
		testbed.getScheduler().runDue();

		verify(event, never()).deferEdit();
		assertEquals(List.of("warning interactions.refused"), replies.recorded());
		assertEquals(List.of(), testbed.getRan());
		assertTrue(testbed.getPrompts().isAsked("rooms:idle.42"));
	}

	private static ButtonInteractionEvent pressedBy(long member) {
		ButtonInteractionEvent event = mock(ButtonInteractionEvent.class, RETURNS_DEEP_STUBS);
		when(event.getComponentId()).thenReturn("yui:prompt.answer#0/rooms:idle.42");
		when(event.getUser().getIdLong()).thenReturn(member);

		return event;
	}
}
