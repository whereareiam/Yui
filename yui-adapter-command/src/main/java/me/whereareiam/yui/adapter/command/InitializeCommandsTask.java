package me.whereareiam.yui.adapter.command;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.adapter.command.exception.DefaultExceptionFormatter;
import me.whereareiam.yui.adapter.command.exception.DefaultExceptionHandlerRegistry;
import me.whereareiam.yui.api.LifecycleTask;
import me.whereareiam.yui.api.Registry;
import me.whereareiam.yui.api.command.CommandService;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.exception.command.CommandException;
import org.incendo.cloud.discord.jda6.JDA6CommandManager;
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
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * The startup step that makes Yui's commands usable: once the texts are loaded ({@code INIT_TRANSLATIONS}), it puts
 * Yui's answers to failed commands in place of Cloud's and registers every command container of Yui's context through
 * {@link CommandService}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class InitializeCommandsTask implements LifecycleTask {
	private final @NotNull CommandService commandService;
	private final @NotNull ApplicationContext ctx;
	private final @NotNull JDA6CommandManager<Interaction> commandManager;
	private final @NotNull DefaultExceptionHandlerRegistry exceptionHandlerRegistry;
	private final @NotNull DefaultExceptionFormatter formatter;

	@Override
	public String getName() {
		return "INIT_COMMANDS";
	}

	@Override
	public List<String> getDependencies() {
		return List.of("INIT_TRANSLATIONS");
	}

	@Override
	public CompletableFuture<Void> start() {
		// Initialize exception handlers before registering commands
		initializeExceptionHandlers();

		commandService.register(ctx);

		return CompletableFuture.completedFuture(null);
	}

	private void initializeExceptionHandlers() {
		log.debug("Initializing exception handlers");

		// Clear default cloud-jda6 exception handlers
		ExceptionController<Interaction> controller = commandManager.exceptionController();
		controller.clearHandlers();

		// Custom handlers for default cloud exceptions
		controller.registerHandler(NoSuchCommandException.class, formatter.noSuchCommandHandler());
		controller.registerHandler(InvalidSyntaxException.class, formatter.invalidSyntaxHandler());
		controller.registerHandler(ArgumentParseException.class, formatter.argumentParseHandler());
		controller.registerHandler(NoPermissionException.class, formatter.noPermissionHandler());
		controller.registerHandler(InvalidCommandSenderException.class, formatter.invalidSenderHandler());

		// Custom CommandException types, then PipelineException and CommandExecutionException (a command's admission
		// refusing it, or its handler throwing) to unwrap a CommandException from them; all before the catch-all,
		// which is registered last and only used if no specific handler matches
		controller.registerHandler(CommandException.class, exceptionHandlerRegistry.createCloudHandler());
		controller.registerHandler(PipelineException.class, formatter.pipelineExceptionHandler());
		controller.registerHandler(CommandExecutionException.class, ExceptionHandler.unwrappingHandler(CommandException.class));
		controller.registerHandler(Throwable.class, formatter.catchAllHandler());

		log.debug("Exception handlers initialized");
	}
}
