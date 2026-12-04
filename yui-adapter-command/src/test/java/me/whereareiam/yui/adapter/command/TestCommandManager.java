package me.whereareiam.yui.adapter.command;

import org.incendo.cloud.CommandManager;
import org.incendo.cloud.execution.ExecutionCoordinator;
import org.incendo.cloud.internal.CommandRegistrationHandler;
import org.jetbrains.annotations.NotNull;

/**
 * A Cloud command manager for tests: it runs commands on the calling thread, registers them nowhere else and lets
 * every sender use every command.
 */
public final class TestCommandManager extends CommandManager<Object> {
	public TestCommandManager() {
		super(ExecutionCoordinator.simpleCoordinator(), CommandRegistrationHandler.nullCommandRegistrationHandler());
	}

	@Override
	public boolean hasPermission(@NotNull Object sender, @NotNull String permission) {
		return true;
	}
}
