package me.whereareiam.yui.assistant.api.exception;

import org.jetbrains.annotations.NotNull;

/**
 * A model called a tool in a way the tool cannot use; the message is answered to the model, which may try again.
 */
public final class ToolMistakeException extends RuntimeException {
	/**
	 * @param message what is wrong, in words the model reads
	 */
	public ToolMistakeException(@NotNull String message) {
		super(message);
	}
}
