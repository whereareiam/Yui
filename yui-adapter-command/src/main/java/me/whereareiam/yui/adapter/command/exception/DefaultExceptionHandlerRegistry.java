package me.whereareiam.yui.adapter.command.exception;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.command.exception.ExceptionResponse;
import me.whereareiam.yui.api.exception.command.CommandException;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import org.incendo.cloud.context.CommandContext;
import org.incendo.cloud.exception.handling.ExceptionHandler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Internal registry for custom exception handlers.
 * <p>
 * This is used internally by the command system. Users should register
 * exception handlers through {@link me.whereareiam.yui.api.command.CommandService#registerExceptionHandler}.
 */
@Component
@RequiredArgsConstructor
public final class DefaultExceptionHandlerRegistry {
	private final @NotNull ExceptionReplies replies;
	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;

	private final Map<Class<? extends CommandException>, Function<CommandException, ExceptionResponse>> handlers = new HashMap<>();

	/**
	 * Registers a handler for a specific exception type.
	 * <p>
	 * This is called internally by {@link me.whereareiam.yui.api.command.CommandService}.
	 *
	 * @param exceptionType The exception type
	 * @param handler       The handler function that creates a response
	 * @param <T>           The exception type
	 */
	@SuppressWarnings("unchecked")
	public <T extends CommandException> void register(
			@NotNull Class<T> exceptionType,
			@NotNull Function<T, ExceptionResponse> handler
	) {
		handlers.put(exceptionType, (Function<CommandException, ExceptionResponse>) handler);
	}

	/**
	 * Creates a cloud exception handler that uses this registry.
	 * <p>
	 * This method bridges between Cloud's exception handling system and Yui's exception system.
	 *
	 * @return The cloud exception handler
	 */
	@NotNull
	public ExceptionHandler<Interaction, CommandException> createCloudHandler() {
		return context -> {
			CommandContext<Interaction> commandContext = context.context();
			reply(commandContext, context.exception());
		};
	}

	/**
	 * Answers a {@link CommandException} that Cloud handed over wrapped in another exception, as one it handed over
	 * as it is.
	 */
	void replyUnwrapped(@NotNull CommandContext<Interaction> commandContext, @NotNull CommandException exception) {
		reply(commandContext, exception);
	}

	// Defers at once where it can, to beat Discord's timeout, and answers with the response of a registered handler,
	// else the exception's own.
	private void reply(CommandContext<Interaction> commandContext, CommandException exception) {
		Interaction interaction = commandContext.sender();
		boolean ephemeralErrors = replies.ephemeralErrors();
		IReplyCallback replyCallback = interaction.getReplyCallback();

		if (replyCallback != null && interaction.getInteractionEvent() != null) {
			replyCallback.deferReply(ephemeralErrors).queue(_ ->
					replies.sendDeferred(commandContext, response(exception, interaction), ephemeralErrors)
			);
			return;
		}

		replies.send(commandContext, response(exception, interaction));
	}

	// The response of the handler of the exception's type or its nearest supertype, else the exception's own.
	private ExceptionResponse response(CommandException exception, Interaction interaction) {
		Function<CommandException, ExceptionResponse> handler = handlerFor(exception.getClass());

		return handler != null ? handler.apply(exception) : exception.createResponse(interaction, texts, embeds);
	}

	private @Nullable Function<CommandException, ExceptionResponse> handlerFor(Class<? extends CommandException> exceptionType) {
		for (Class<?> type = exceptionType; type != null && CommandException.class.isAssignableFrom(type); type = type.getSuperclass()) {
			Function<CommandException, ExceptionResponse> handler = handlers.get(type);
			if (handler != null) return handler;
		}

		return null;
	}
}
