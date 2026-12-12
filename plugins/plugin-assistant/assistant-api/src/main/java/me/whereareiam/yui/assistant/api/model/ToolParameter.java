package me.whereareiam.yui.assistant.api.model;

import lombok.Value;
import me.whereareiam.yui.assistant.api.type.ParameterKind;
import org.jetbrains.annotations.NotNull;

/**
 * What a model passes to a tool: a parameter's name, kind and description.
 */
@Value
public class ToolParameter {
	@NotNull String name;
	@NotNull ParameterKind kind;
	@NotNull String description;
	boolean required;

	/**
	 * A text the model must give.
	 *
	 * @param name        the parameter's name
	 * @param description what it is
	 * @return the parameter
	 */
	public static @NotNull ToolParameter text(@NotNull String name, @NotNull String description) {
		return new ToolParameter(name, ParameterKind.TEXT, description, true);
	}

	/**
	 * A text the model may give.
	 *
	 * @param name        the parameter's name
	 * @param description what it is, and what leaving it out means
	 * @return the parameter
	 */
	public static @NotNull ToolParameter optionalText(@NotNull String name, @NotNull String description) {
		return new ToolParameter(name, ParameterKind.TEXT, description, false);
	}

	/**
	 * A whole number the model must give.
	 *
	 * @param name        the parameter's name
	 * @param description what it is
	 * @return the parameter
	 */
	public static @NotNull ToolParameter whole(@NotNull String name, @NotNull String description) {
		return new ToolParameter(name, ParameterKind.WHOLE, description, true);
	}

	/**
	 * A list of texts the model must give.
	 *
	 * @param name        the parameter's name
	 * @param description what it is
	 * @return the parameter
	 */
	public static @NotNull ToolParameter texts(@NotNull String name, @NotNull String description) {
		return new ToolParameter(name, ParameterKind.TEXTS, description, true);
	}
}
