package me.whereareiam.yui.api.panel;

import me.whereareiam.yui.api.model.Fluctlight;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;

/**
 * The panels Yui keeps: the ones of {@code panels/}, and any a plugin keeps. A plugin's service qualifies the ids it
 * names with the plugin's id ({@code rooms:room-123}), and the panels it keeps are let go when it stops: their messages
 * stay as they are until it keeps them again, and their controls answer that they are not available.
 *
 * <pre>{@code
 * panels.keep(Panel.builder()
 *         .id("room-" + room.getIdLong())
 *         .channel(room.getIdLong())
 *         .placement(Panel.Placement.pinned())
 *         .content((PanelDrawing) () -> List.of(settings(room)))
 *         .control(ActionButton.builder().action("rooms:lock").requires(owner).build())
 *         .build());
 * panels.redraw("room-" + room.getIdLong());
 * }</pre>
 */
public interface PanelService {
	/**
	 * Keeps a panel, or takes the changes of one kept already: its message is posted, or edited in place when what it
	 * shows or its controls changed, or posted in its new channel when its channel did, its old message deleted. Its
	 * controls are bound to their actions first; while Yui starts, a panel is posted once every plugin started.
	 *
	 * @param panel the panel
	 * @throws IllegalArgumentException when its controls take more rows than a message holds, or, after Yui started,
	 *                                  when a control names no action or its input or requirements do not fit
	 */
	void keep(@NotNull Panel panel);

	/**
	 * Draws a kept panel again, such as a drawn one whose state changed, and edits its message when what it shows
	 * changed. A panel that is not kept is left alone.
	 *
	 * @param id the panel's id
	 */
	void redraw(@NotNull String id);

	/**
	 * Stops keeping a panel and deletes its message.
	 *
	 * @param id the panel's id
	 */
	void drop(@NotNull String id);

	/**
	 * Answers an interaction with a panel only the member sees, such as a view of a ticket whose controls depend on who
	 * asked: its texts and its controls' labels in the member's language, its controls bound to their actions like a
	 * kept panel's. It is not kept: its channel and placement are not read, it carries no translate button, and its
	 * controls answer for as long as Discord shows such a reply, 15 minutes, and not after a restart.
	 *
	 * <pre>{@code
	 * @Action("manage")
	 * public void manage(ActionContext context) {
	 *     panels.reply(context.getInteraction(), context.getMember(), managePanel(context.getMember()));
	 * }
	 * }</pre>
	 *
	 * @param interaction the interaction to answer, not answered yet
	 * @param member      who sees it
	 * @param panel       the panel; its id names it in problems
	 * @throws IllegalArgumentException when its controls take more rows than a message holds, or a control names no
	 *                                  action or its input or requirements do not fit
	 */
	void reply(@NotNull IReplyCallback interaction, @NotNull Fluctlight member, @NotNull Panel panel);

	/**
	 * @return the panels kept now; a plugin's service lists only the plugin's own
	 */
	@NotNull Collection<Panel> panels();
}
