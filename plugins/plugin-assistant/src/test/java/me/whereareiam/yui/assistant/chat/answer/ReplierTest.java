package me.whereareiam.yui.assistant.chat.answer;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReplierTest {
	@Test
	void aShortAnswer_IsOneMessage() {
		assertEquals(List.of("Hello Ann"), Replier.parts("Hello Ann"));
	}

	@Test
	void aLongAnswer_IsSplitAtALineBreakIntoMessagesDiscordTakes() {
		String first = "a".repeat(1500);
		String second = "b".repeat(1500);

		List<String> parts = Replier.parts(first + "\n" + second);

		assertEquals(List.of(first, second), parts);
	}

	@Test
	void anAnswerWithoutLineBreaks_IsCutAtTheLongestMessage() {
		List<String> parts = Replier.parts("c".repeat(4500));

		assertEquals(3, parts.size());
		assertTrue(parts.stream().allMatch(part -> part.length() <= Replier.MESSAGE_LENGTH));
	}
}
