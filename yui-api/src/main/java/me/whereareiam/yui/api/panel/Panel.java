package me.whereareiam.yui.api.panel;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Singular;
import lombok.Value;
import me.whereareiam.yui.api.action.ActionButton;
import me.whereareiam.yui.api.action.ActionControl;
import me.whereareiam.yui.api.action.ActionMenu;
import me.whereareiam.yui.api.component.ButtonGrid;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.api.panel.type.PanelKind;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * A message Yui keeps in a channel: posted, edited in place when what it shows changed and left alone otherwise, posted
 * again when someone deleted it, moved when its channel changes, and taken up again after a restart. What it shows is
 * its {@link #getContent() content}, fixed texts or embeds its owner draws; under it are its
 * {@link #getControls() controls}, buttons and menus that each set off an action.
 *
 * <pre>{@code
 * panels.keep(Panel.builder()
 *         .id("winter")
 *         .channel(announcements)
 *         .placement(Panel.Placement.pinned())
 *         .content(PanelTexts.builder().title(MESSAGES.winter().title()).translate(true).build())
 *         .control(ActionButton.builder().action("tickets:open").with("topic", "winter").build())
 *         .build());
 * }</pre>
 */
@Value
@Builder(toBuilder = true)
public class Panel {
	/**
	 * How many rows of controls a message holds, Discord's limit: up to {@value ButtonGrid#ROW} buttons to a row, and a
	 * menu to a row of its own.
	 */
	public static final int MAX_ROWS = 5;

	/**
	 * Names the panel. The panels of {@code panels/} are named by the files; a plugin's are qualified with its id, as
	 * {@code rooms:room-123}, so they never meet.
	 */
	@NotNull String id;

	/**
	 * The channel it is posted in, by id.
	 */
	long channel;

	@Builder.Default
	@NotNull Placement placement = Placement.kept();

	@NotNull PanelContent content;

	/**
	 * Its buttons and menus, in their order: buttons side by side, {@value ButtonGrid#ROW} to a row, and each menu on a
	 * row of its own. With the translate button of {@link PanelTexts#isTranslate()} they take at most {@value #MAX_ROWS} rows.
	 *
	 * @see ActionButton
	 * @see ActionMenu
	 */
	@Singular
	@NotNull List<ActionControl> controls;

	/**
	 * How a panel stays in its channel: in place, as the newest message, or pinned.
	 *
	 * <pre>{@code
	 * Panel.Placement.newest(30, Duration.ofMinutes(5));
	 * }</pre>
	 */
	@Value
	@AllArgsConstructor(access = AccessLevel.PRIVATE)
	public static class Placement {
		@NotNull PanelKind kind;

		/**
		 * For {@link PanelKind#NEWEST}: how many messages must come after it before it moves down.
		 */
		int after;

		/**
		 * For {@link PanelKind#NEWEST}: how long the channel must then be quiet.
		 */
		@NotNull Duration quiet;

		/**
		 * @return one message, edited in place
		 */
		public static @NotNull Placement kept() {
			return new Placement(PanelKind.KEPT, 0, Duration.ofSeconds(0));
		}

		/**
		 * @return one message, edited in place and pinned
		 */
		public static @NotNull Placement pinned() {
			return new Placement(PanelKind.PINNED, 0, Duration.ofSeconds(0));
		}

		/**
		 * @return the newest message of its channel, moving down after 15 messages and 2 quiet minutes
		 */
		public static @NotNull Placement newest() {
			return newest(15, Duration.ofMinutes(2));
		}

		/**
		 * @param after how many messages must come after it, at least 1
		 * @param quiet how long the channel must then be quiet
		 * @return the newest message of its channel, moving down after so many messages once the channel was so long
		 * quiet; a quiet channel with a message or two keeps it where it is
		 */
		public static @NotNull Placement newest(int after, @NotNull Duration quiet) {
			return new Placement(PanelKind.NEWEST, Math.max(1, after), quiet);
		}
	}
}
