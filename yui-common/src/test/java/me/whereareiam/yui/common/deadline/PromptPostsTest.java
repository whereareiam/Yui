package me.whereareiam.yui.common.deadline;

import me.whereareiam.yui.api.deadline.prompt.Prompt;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PromptPostsTest {
	private static final Prompt.Answer BUTTON = Prompt.Answer.button("Keep", "kept");
	private static final Prompt.Answer MENU = Prompt.Answer.menu("Pass it to…", "passed", List.of(Prompt.Answer.option("Tomo", "789")));

	@Test
	void rows_PutFollowingButtonsInRowsOfFive() {
		assertEquals(List.of(List.of(0, 1, 2, 3, 4), List.of(5)), PromptPosts.rows(Collections.nCopies(6, BUTTON)));
	}

	@Test
	void rows_GiveAMenuARowOfItsOwnInTheAnswersOrder() {
		List<Prompt.Answer> answers = List.of(BUTTON, BUTTON, MENU, BUTTON, MENU);

		assertEquals(List.of(List.of(0, 1), List.of(2), List.of(3), List.of(4)), PromptPosts.rows(answers));
	}
}
