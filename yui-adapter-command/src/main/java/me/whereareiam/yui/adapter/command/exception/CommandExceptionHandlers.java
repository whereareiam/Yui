package me.whereareiam.yui.adapter.command.exception;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.command.exception.CommandException;
import org.incendo.cloud.exception.ArgumentParseException;
import org.incendo.cloud.exception.CommandExecutionException;
import org.incendo.cloud.exception.InvalidCommandSenderException;
import org.incendo.cloud.exception.InvalidSyntaxException;
import org.incendo.cloud.exception.NoPermissionException;
import org.incendo.cloud.exception.NoSuchCommandException;
import org.incendo.cloud.exception.handling.ExceptionController;
import org.incendo.cloud.exception.handling.ExceptionHandler;
import org.incendo.cloud.services.PipelineException;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

/**
 * Yui's answers to failed commands, in place of Cloud's: Cloud's own failures in Yui's words, a
 * {@link CommandException} with its own response, also when it comes wrapped in a {@link PipelineException} or a
 * {@link CommandExecutionException} (a command's admission refusing it, or its handler throwing), and whatever else
 * as an unexpected failure.
 */
@Component
@RequiredArgsConstructor
public class CommandExceptionHandlers {
	private final @NotNull DefaultExceptionHandlerRegistry registry;
	private final @NotNull DefaultExceptionFormatter formatter;

	/**
	 * Replaces the controller's handlers with Yui's.
	 *
	 * @param controller the command manager's exception controller
	 */
	public void install(@NotNull ExceptionController<Interaction> controller) {
		controller.clearHandlers();

		controller.registerHandler(NoSuchCommandException.class, formatter.noSuchCommandHandler());
		controller.registerHandler(InvalidSyntaxException.class, formatter.invalidSyntaxHandler());
		controller.registerHandler(ArgumentParseException.class, formatter.argumentParseHandler());
		controller.registerHandler(NoPermissionException.class, formatter.noPermissionHandler());
		controller.registerHandler(InvalidCommandSenderException.class, formatter.invalidSenderHandler());

		// The catch-all goes last and is used only when no handler above matches.
		controller.registerHandler(CommandException.class, registry.createCloudHandler());
		controller.registerHandler(PipelineException.class, formatter.pipelineExceptionHandler());
		controller.registerHandler(CommandExecutionException.class, ExceptionHandler.unwrappingHandler(CommandException.class));
		controller.registerHandler(Throwable.class, formatter.catchAllHandler());
	}
}
