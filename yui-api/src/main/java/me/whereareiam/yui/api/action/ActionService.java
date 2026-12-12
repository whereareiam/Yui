package me.whereareiam.yui.api.action;

import org.jetbrains.annotations.NotNull;

/**
 * Yui's actions, offered by Yui and its plugins with {@link me.whereareiam.yui.api.annotation.Action}: binds the
 * buttons that set them off, and the binding runs the action when its button is pressed. A button is bound by whoever
 * shows it, such as Posts for a kept post, from what it keeps; a click finds the binding again from that, so a button
 * keeps working after a restart.
 *
 * <pre>{@code
 * ActionBinding binding = actions.bind("plugins/posts/posts/server.yml at guide.buttons[0]", button);
 * binding.checked().thenRun(() -> post(binding.label()));
 *
 * @ComponentListener("action")
 * public void onAction(Fluctlight member, ButtonInteractionEvent event) {
 *     bindingOf(event).run(ActionContext.of(member, event));
 * }
 * }</pre>
 */
public interface ActionService {
	/**
	 * Binds a button to its action: finds the action, reads the button's input into the action's type and binds its
	 * requirements. While Yui starts, before every plugin started, this waits until they have, and a button that does
	 * not hold then stops Yui; afterwards it happens at once.
	 *
	 * @param place  where the button is written, such as {@code plugins/posts/posts/server.yml at guide.buttons[0]}, to
	 *               name it in a problem
	 * @param button the button
	 * @return the binding
	 * @throws IllegalArgumentException after Yui started, when there is no such action, or the input or the
	 *                                  requirements do not fit, naming the place and the path
	 */
	@NotNull ActionBinding bind(@NotNull String place, @NotNull ActionButton button);
}
