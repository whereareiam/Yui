package me.whereareiam.yui.api.action;

import org.jetbrains.annotations.NotNull;

/**
 * Yui's actions, offered by Yui and its plugins with {@link me.whereareiam.yui.api.annotation.Action}: binds the
 * buttons and menus that set them off, and the binding runs the action when its control is used. A control is bound by
 * whoever shows it, such as Yui for a panel's controls, from what it keeps; a click finds the binding again from that,
 * so a control keeps working after a restart.
 *
 * <pre>{@code
 * ActionBinding binding = actions.bind("panels/server: guide.buttons[0]", button);
 * binding.checked().thenRun(() -> show(binding.label()));
 *
 * @ComponentListener("action")
 * public void onAction(Fluctlight member, ButtonInteractionEvent event) {
 *     bindingOf(event).run(ActionContext.of(member, event));
 * }
 * }</pre>
 */
public interface ActionService {
	/**
	 * Binds a button or menu to its action: finds the action, reads the control's input into the action's type, every
	 * option of a menu in turn, and binds its requirements. While Yui starts, before every plugin started, this waits
	 * until they have, and a control that does not hold then stops Yui; afterwards it happens at once.
	 *
	 * @param place   where the control is written, such as {@code panels/server: guide.buttons[0]}, to name it in a
	 *                problem
	 * @param control the button or menu
	 * @return the binding
	 * @throws IllegalArgumentException after Yui started, when there is no such action, a menu has no options or too
	 *                                  many, or the input or the requirements do not fit, naming the place and the path
	 */
	@NotNull ActionBinding bind(@NotNull String place, @NotNull ActionControl control);
}
