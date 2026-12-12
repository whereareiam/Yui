package me.whereareiam.yui.api.action;

import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * Something under a message that sets off an action: a button, {@link ActionButton}, a menu of options,
 * {@link ActionMenu}, or a menu of members, roles or channels, {@link ActionPicker}.
 * Either names its action by its full name, the action's input, who may use it and a label of its own, and is bound by
 * {@link ActionService#bind} by whoever shows it.
 *
 * <pre>{@code
 * List<ActionControl> controls = List.of(
 *         ActionButton.builder().action("rooms:lock").build(),
 *         ActionMenu.builder().action("rooms:limit").input("limit")
 *                 .option(new ActionMenu.Option("2", MESSAGES.limit().two()))
 *                 .option(new ActionMenu.Option("5", MESSAGES.limit().five()))
 *                 .build()
 * );
 * }</pre>
 */
public sealed interface ActionControl permits ActionButton, ActionMenu, ActionPicker {
	/**
	 * @return the action, {@code <plugin>:<name>} for a plugin's ({@code tickets:open}) and the name alone for Yui's own
	 */
	@NotNull String getAction();

	/**
	 * @return the action's input as written, read into the type the action takes the way configuration files are read
	 */
	@NotNull Map<String, Object> getWith();

	/**
	 * @return what the member who uses it must meet, the conditions of {@code commands.yml}, before the action's own checks
	 */
	@NotNull Requirements getRequires();

	/**
	 * @return a label of its own in place of the action's, used when the installation wrote this text; a menu shows it
	 * as its placeholder
	 */
	@Nullable Message getLabel();
}
