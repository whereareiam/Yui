package me.whereareiam.yui.api.component;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Lays buttons out in rows, as many to a row as Discord allows. Put the buttons that belong at the end, such as
 * Continue or Cancel, last in the list: they fill what the last row leaves free.
 *
 * <pre>{@code
 * List<Button> buttons = new ArrayList<>(picker.buttons(PATH, languages, member, attributes));
 * buttons.add(proceed);
 * message.setComponents(ButtonGrid.rows(buttons));
 * }</pre>
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class ButtonGrid {
	/**
	 * The most buttons Discord shows in one row.
	 */
	public static final int ROW = 5;

	/**
	 * @param buttons the buttons, in order
	 * @return the rows holding them, none for no buttons
	 */
	public static @NotNull List<ActionRow> rows(@NotNull List<? extends Button> buttons) {
		List<ActionRow> rows = new ArrayList<>();
		for (int start = 0; start < buttons.size(); start += ROW)
			rows.add(ActionRow.of(buttons.subList(start, Math.min(start + ROW, buttons.size()))));

		return rows;
	}
}
