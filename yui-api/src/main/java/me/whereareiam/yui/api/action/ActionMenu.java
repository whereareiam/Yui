package me.whereareiam.yui.api.action;

import lombok.Builder;
import lombok.Singular;
import lombok.Value;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

/**
 * A menu that sets off an action with the options a member chose: their values land in the action's input under
 * {@link #getInput()}, beside the rest of {@link #getWith()}, as one value when the menu takes one and as a list when it
 * takes more. Every option's value is read into the action's input type when the menu is bound, so a value the action
 * does not take is refused then, named by its option.
 *
 * <pre>{@code
 * ActionMenu.builder()
 *         .action("rooms:limit")
 *         .input("limit")
 *         .label(MESSAGES.limit().placeholder())
 *         .option(new ActionMenu.Option("2", MESSAGES.limit().two()))
 *         .option(new ActionMenu.Option("5", MESSAGES.limit().five()))
 *         .requires(owner)
 *         .build();
 * }</pre>
 */
@Value
@Builder(toBuilder = true)
public class ActionMenu implements ActionControl {
	/**
	 * How many options a menu holds, Discord's limit.
	 */
	public static final int MAX_OPTIONS = 25;

	@NotNull String action;

	/**
	 * The name of the field of the action's input that takes the chosen option's value, such as {@code limit}.
	 */
	@NotNull String input;

	/**
	 * The rest of the action's input, the same for every option.
	 */
	@Singular("with")
	@NotNull Map<String, Object> with;

	@Builder.Default
	@NotNull Requirements requires = Requirements.none();

	/**
	 * The menu's placeholder, in place of the action's label, used when the installation wrote this text.
	 */
	@Nullable Message label;

	/**
	 * The options, in their order: one to {@value #MAX_OPTIONS}.
	 */
	@Singular
	@NotNull List<Option> options;

	/**
	 * How many options must be chosen, at least 1.
	 */
	@Builder.Default
	int min = 1;

	/**
	 * How many options may be chosen, at most as many as it has; more than 1 gives the action a list.
	 */
	@Builder.Default
	int max = 1;

	/**
	 * One option of a menu: the value the action takes when a member chooses it, and the label they read.
	 */
	@Value
	public static class Option {
		/**
		 * What lands in the action's input, as written in a configuration file, such as {@code 5}.
		 */
		@NotNull String value;

		@NotNull Message label;
	}
}
