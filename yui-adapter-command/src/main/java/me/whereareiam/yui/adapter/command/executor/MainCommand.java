package me.whereareiam.yui.adapter.command.executor;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.annotation.command.Command;
import me.whereareiam.yui.api.annotation.command.Definition;
import me.whereareiam.yui.api.command.Interaction;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

/**
 * {@code /yui} alone: the root of Yui's own commands, which answers as {@link HelpCommand} does without a category,
 * so a member who only knows the prefix finds the rest.
 */
@Component
@RequiredArgsConstructor
public class MainCommand {
	private final @NotNull HelpCommand helpCommand;

	@Definition("main")
	@Command("main")
	public void onCommand(@NotNull Interaction interaction) {
		helpCommand.onCommand(interaction, null);
	}
}
