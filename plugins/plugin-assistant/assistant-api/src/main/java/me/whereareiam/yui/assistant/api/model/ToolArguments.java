package me.whereareiam.yui.assistant.api.model;

import me.whereareiam.yui.assistant.api.exception.ToolMistakeException;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * The arguments a model called a tool with. Reading one that is missing or of another kind throws a
 * {@link ToolMistakeException}, which is answered to the model.
 */
public interface ToolArguments {
	/**
	 * A text the model must give.
	 *
	 * @param name the parameter's name
	 * @return the text
	 */
	@NotNull String text(@NotNull String name);

	/**
	 * A text the model may give.
	 *
	 * @param name the parameter's name
	 * @return the text, or empty
	 */
	@NotNull Optional<String> optionalText(@NotNull String name);

	/**
	 * A whole number the model must give.
	 *
	 * @param name the parameter's name
	 * @return the number
	 */
	int whole(@NotNull String name);

	/**
	 * A whole number the model may give.
	 *
	 * @param name the parameter's name
	 * @return the number, or empty
	 */
	@NotNull OptionalInt optionalWhole(@NotNull String name);

	/**
	 * A list of texts the model must give.
	 *
	 * @param name the parameter's name
	 * @return the texts
	 */
	@NotNull List<String> texts(@NotNull String name);
}
