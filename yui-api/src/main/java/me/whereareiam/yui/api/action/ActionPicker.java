package me.whereareiam.yui.api.action;

import lombok.Builder;
import lombok.Singular;
import lombok.Value;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.semantica.Message;
import net.dv8tion.jda.api.components.selections.EntitySelectMenu;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Set;

/**
 * A menu of members, roles or channels that sets off an action with the ones a member picked: their ids land in the
 * action's input under {@link #getInput()}, beside the rest of {@link #getWith()}, as one id when the picker takes one
 * and as a list of ids when it takes more.
 *
 * <pre>{@code
 * ActionPicker.builder()
 *         .action("rooms:invite")
 *         .input("members")
 *         .target(EntitySelectMenu.SelectTarget.USER)
 *         .max(10)
 *         .requires(owner)
 *         .build();
 * }</pre>
 */
@Value
@Builder(toBuilder = true)
public class ActionPicker implements ActionControl {
	/**
	 * How many a picker takes at most, Discord's limit.
	 */
	public static final int MAX_VALUES = 25;

	@NotNull String action;

	/**
	 * The name of the field of the action's input that takes the picked ids, such as {@code members}.
	 */
	@NotNull String input;

	/**
	 * The rest of the action's input, the same whoever is picked.
	 */
	@Singular("with")
	@NotNull Map<String, Object> with;

	@Builder.Default
	@NotNull Requirements requires = Requirements.none();

	/**
	 * The picker's placeholder, in place of the action's label, used when the installation wrote this text.
	 */
	@Nullable Message label;

	/**
	 * What it offers: members, roles, channels, or more of them at once.
	 */
	@Singular
	@NotNull Set<EntitySelectMenu.SelectTarget> targets;

	/**
	 * How many must be picked, at least 1.
	 */
	@Builder.Default
	int min = 1;

	/**
	 * How many may be picked, at most {@value #MAX_VALUES}; more than 1 gives the action a list.
	 */
	@Builder.Default
	int max = 1;
}
