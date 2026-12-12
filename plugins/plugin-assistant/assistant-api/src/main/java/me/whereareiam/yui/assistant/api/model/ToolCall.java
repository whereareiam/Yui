package me.whereareiam.yui.assistant.api.model;

import lombok.Value;
import org.jetbrains.annotations.NotNull;

/**
 * A tool's call for one message: where the message is, and what the model passed.
 */
@Value
public class ToolCall {
	/**
	 * The message the agent answers, and who wrote it.
	 */
	@NotNull ToolContext context;

	/**
	 * The model's arguments.
	 */
	@NotNull ToolArguments arguments;
}
