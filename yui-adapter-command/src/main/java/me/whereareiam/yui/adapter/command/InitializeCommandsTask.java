package me.whereareiam.yui.adapter.command;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.adapter.command.exception.CommandExceptionHandlers;
import me.whereareiam.yui.api.LifecycleTask;
import me.whereareiam.yui.api.Registry;
import me.whereareiam.yui.api.command.CommandService;
import me.whereareiam.yui.api.command.Interaction;
import org.incendo.cloud.discord.jda6.JDA6CommandManager;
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
@Component
@RequiredArgsConstructor
public class InitializeCommandsTask implements LifecycleTask {
	private final @NotNull CommandService commandService;
	private final @NotNull ApplicationContext ctx;
	private final @NotNull JDA6CommandManager<Interaction> commandManager;
	private final @NotNull CommandExceptionHandlers handlers;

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
		// Yui's answers to failed commands are in place before any command is registered
		handlers.install(commandManager.exceptionController());

		commandService.register(ctx, ctx.getBeansOfType(Object.class).values());

		return CompletableFuture.completedFuture(null);
	}
}
