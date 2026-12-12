package me.whereareiam.yui.api.component;

import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.buttons.ButtonStyle;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Buttons laid out in rows of five, in order, the last row holding what is left.
 */
class ButtonGridTest {
	@Test
	void noButtons_MakeNoRows() {
		assertTrue(ButtonGrid.rows(List.of()).isEmpty());
	}

	@Test
	void buttons_FillRowsOfFiveInOrder() {
		List<ActionRow> rows = ButtonGrid.rows(buttons(12));

		assertEquals(List.of(5, 5, 2), rows.stream().map(row -> row.getButtons().size()).toList());
		assertEquals("b5", rows.get(1).getButtons().getFirst().getCustomId());
		assertEquals("b11", rows.get(2).getButtons().getLast().getCustomId());
	}

	@Test
	void aFullRow_IsNotFollowedByAnEmptyOne() {
		assertEquals(2, ButtonGrid.rows(buttons(10)).size());
	}

	private static List<Button> buttons(int count) {
		return IntStream.range(0, count).mapToObj(index -> Button.of(ButtonStyle.SECONDARY, "b" + index, "Button")).toList();
	}
}
