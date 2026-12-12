package me.whereareiam.yui.api.action;

import lombok.Builder;
import lombok.Singular;
import lombok.Value;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * A button that sets off an action, as an installation or a plugin writes it: the action by its full name, its input,
 * who may press it, and a label of its own.
 *
 * <pre>{@code
 * ActionButton.builder()
 *         .action("tickets:open")
 *         .with("topic", "socialismus")
 *         .requires(reader.parse("- audience: customer", Requirements.class))
 *         .build();
 * }</pre>
 */
@Value
@Builder(toBuilder = true)
public class ActionButton implements ActionControl {
	/**
	 * The action, {@code <plugin>:<name>} for a plugin's ({@code tickets:open}) and the name alone for Yui's own.
	 */
	@NotNull String action;

	/**
	 * The action's input, read into the type the action takes, the way configuration files are read. An action without
	 * input takes none.
	 */
	@Singular("with")
	@NotNull Map<String, Object> with;

	/**
	 * What the member who presses it must meet, the conditions of {@code commands.yml}, before the action's own checks.
	 */
	@Builder.Default
	@NotNull Requirements requires = Requirements.none();

	/**
	 * A label of its own, in place of the action's, used when the installation wrote this text.
	 */
	@Nullable Message label;
}
