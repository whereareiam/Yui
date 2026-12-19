package me.whereareiam.yui.api.exception.command;

import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.command.exception.ExceptionResponse;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import org.jetbrains.annotations.NotNull;

/**
 * Base exception class for custom command exceptions in Yui.
 * <p>
 * Custom exceptions should extend this class and implement {@link #createResponse(Interaction, TextService, Embeds)}
 * to define what message or embed should be sent when the exception occurs.
 * <p>
 * Example usage:
 * <pre>{@code
 * public class MutedException extends CommandException {
 *     @Override
 *     public ExceptionResponse createResponse(Interaction interaction, TextService texts, Embeds embeds) {
 *         return ExceptionResponse.message(texts.resolve(MESSAGES.muted(), interaction.getFluctlight()));
 *     }
 * }
 * }</pre>
 */
@SuppressWarnings("unused")
public abstract class CommandException extends RuntimeException {
	/**
	 * Creates a new command exception.
	 */
	protected CommandException() {
		super();
	}

	/**
	 * Creates a new command exception with a message.
	 *
	 * @param message The exception message
	 */
	protected CommandException(@NotNull String message) {
		super(message);
	}
	
	/**
	 * Creates a new command exception with a message and cause.
	 *
	 * @param message The exception message
	 * @param cause   The cause
	 */
	protected CommandException(@NotNull String message, @NotNull Throwable cause) {
		super(message, cause);
	}
	
	/**
	 * Creates a new command exception with a cause.
	 *
	 * @param cause The cause
	 */
	protected CommandException(@NotNull Throwable cause) {
		super(cause);
	}
	
	/**
	 * Creates the response that should be sent when this exception occurs.
	 * <p>
	 * This method is called by the exception handler system to determine
	 * what message or embed to send to the fluctlight.
	 *
	 * @param interaction The interaction providing fluctlight and command information
	 * @param texts       resolves the response's messages in the member's language
	 * @return The response to send (message or embed)
	 */
	@NotNull
	public abstract ExceptionResponse createResponse(
			@NotNull Interaction interaction,
			@NotNull TextService texts,
			@NotNull Embeds embeds
	);
}
