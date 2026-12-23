package me.whereareiam.yui.adapter.command.exception;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.command.exception.CommandException;
import me.whereareiam.yui.api.command.exception.ExceptionResponse;
import me.whereareiam.yui.api.message.CommandErrorMessages;
import me.whereareiam.yui.api.message.GeneratedCommandErrorMessages;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import net.dv8tion.jda.api.EmbedBuilder;
import org.incendo.cloud.context.CommandContext;
import org.incendo.cloud.exception.ArgumentParseException;
import org.incendo.cloud.exception.InvalidCommandSenderException;
import org.incendo.cloud.exception.InvalidSyntaxException;
import org.incendo.cloud.exception.NoPermissionException;
import org.incendo.cloud.exception.NoSuchCommandException;
import org.incendo.cloud.exception.handling.ExceptionHandler;
import org.incendo.cloud.services.PipelineException;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.function.Function;

/**
 * Formats default cloud exceptions in the configured embeds and the reader's language.
 * <p>
 * This formatter replaces the default cloud-jda6 exception handlers with
 * custom handlers that send styled embeds instead of plain messages.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public final class DefaultExceptionFormatter {
	private static final CommandErrorMessages MESSAGES = new GeneratedCommandErrorMessages();

	private final @NotNull ExceptionReplies replies;
	private final @NotNull TextService texts;
	private final @NotNull DefaultExceptionHandlerRegistry exceptionHandlerRegistry;
	private final @NotNull Embeds embeds;

	/**
	 * Creates an exception handler for {@link NoSuchCommandException}.
	 */
	@NotNull
	public ExceptionHandler<Interaction, NoSuchCommandException> noSuchCommandHandler() {
		return context -> reply(context.context(), interaction ->
				embed(interaction, MESSAGES.command().title(), MESSAGES.command().description())
		);
	}

	/**
	 * Creates an exception handler for {@link InvalidSyntaxException}.
	 */
	@NotNull
	public ExceptionHandler<Interaction, InvalidSyntaxException> invalidSyntaxHandler() {
		return context -> {
			String correctSyntax = context.exception().correctSyntax();
			reply(context.context(), interaction -> embed(interaction, MESSAGES.syntax().title(), MESSAGES.syntax().description())
					.addField(
							texts.resolve(MESSAGES.syntax().correctUsage(), interaction.getFluctlight()),
							"`" + correctSyntax + "`",
							false
					)
			);
		};
	}

	/**
	 * Creates an exception handler for {@link ArgumentParseException}.
	 */
	@NotNull
	public ExceptionHandler<Interaction, ArgumentParseException> argumentParseHandler() {
		return context -> {
			String errorMessage = context.exception().getCause().getMessage();
			reply(context.context(), interaction -> embed(interaction, MESSAGES.argument().title(), MESSAGES.argument().description())
					.addField(texts.resolve(MESSAGES.argument().errorDetails(), interaction.getFluctlight()), errorMessage, false)
			);
		};
	}

	/**
	 * Creates an exception handler for {@link NoPermissionException}.
	 */
	@NotNull
	public ExceptionHandler<Interaction, NoPermissionException> noPermissionHandler() {
		return context -> {
			String permission = context.exception().permissionResult().permission().permissionString();
			reply(context.context(), interaction -> embed(interaction, MESSAGES.permission().title(), MESSAGES.permission().description())
					.addField(texts.resolve(MESSAGES.permission().requiredPermission(), interaction.getFluctlight()), permission, false)
			);
		};
	}

	/**
	 * Creates an exception handler for {@link InvalidCommandSenderException}.
	 */
	@NotNull
	public ExceptionHandler<Interaction, InvalidCommandSenderException> invalidSenderHandler() {
		return context -> reply(context.context(), interaction ->
				embed(interaction, MESSAGES.sender().title(), MESSAGES.sender().description())
		);
	}

	/**
	 * Creates an exception handler for {@link PipelineException}.
	 * <p>
	 * PipelineException wraps exceptions thrown during pipeline execution. If the cause is a
	 * {@link CommandException}, it will be unwrapped and handled by the CommandException handler.
	 * Otherwise, it is treated as an unexpected exception and logged.
	 */
	@NotNull
	public ExceptionHandler<Interaction, PipelineException> pipelineExceptionHandler() {
		return context -> {
			PipelineException pipelineException = context.exception();
			Throwable cause = pipelineException.getCause();
			if (cause instanceof CommandException commandException) {
				exceptionHandlerRegistry.replyUnwrapped(context.context(), commandException);
				return;
			}

			log.error("Unexpected exception wrapped in PipelineException", pipelineException);

			Throwable exceptionToShow = cause != null ? cause : pipelineException;
			replyUnexpected(context.context(), exceptionToShow.getMessage());
		};
	}

	/**
	 * Creates a catch-all exception handler for any unhandled exceptions.
	 * <p>
	 * This handler will only be used if no more specific handler is registered for the exception type.
	 * Registered handlers (including custom CommandException handlers) take precedence.
	 * <p>
	 * Unexpected exceptions are logged to the console for debugging purposes.
	 */
	@NotNull
	public ExceptionHandler<Interaction, Throwable> catchAllHandler() {
		return context -> {
			Throwable exception = context.exception();
			log.error("Unexpected exception occurred during command execution", exception);

			Throwable cause = exception.getCause();
			replyUnexpected(context.context(), cause != null ? cause.getMessage() : exception.getMessage());
		};
	}

	// Answers with the unexpected error embed, naming what went wrong.
	private void replyUnexpected(CommandContext<Interaction> commandContext, @Nullable String message) {
		String errorMessage = message == null || message.isEmpty() ? "An unexpected error occurred" : message;

		reply(commandContext, interaction ->
				embed(interaction, MESSAGES.unexpected().title(), MESSAGES.unexpected().description(errorMessage))
		);
	}

	// Defers the reply first, if possible, and makes the embed for the member once it is deferred.
	private void reply(CommandContext<Interaction> commandContext, Function<Interaction, EmbedBuilder> embed) {
		replies.reply(commandContext, () -> ExceptionResponse.embed(embed.apply(commandContext.sender())));
	}

	private EmbedBuilder embed(Interaction interaction, Message title, Message description) {
		return embeds.error()
				.setTitle(texts.resolve(title, interaction.getFluctlight()))
				.setDescription(texts.resolve(description, interaction.getFluctlight()));
	}
}
