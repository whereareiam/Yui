package me.whereareiam.yui.adapter.command.factory;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.adapter.command.definition.CommandDefinitionRegistry;
import me.whereareiam.yui.adapter.command.fluctlight.FluctlightParser;
import me.whereareiam.yui.adapter.command.permission.CommandDefaultPermissions;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.message.TextService;
import org.incendo.cloud.CommandTree;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

/**
 * Makes the factory that turns a command manager's tree into Discord's commands, with what it needs from Yui.
 */
@Component
@RequiredArgsConstructor
public class YuiCommandFactories {
	private final @NotNull CommandDefinitionRegistry definitionRegistry;
	private final @NotNull FluctlightParser fluctlightParser;
	private final @NotNull CommandDefaultPermissions defaultPermissions;
	private final @NotNull TextService texts;

	/**
	 * @param tree the command manager's tree
	 * @return the factory of its Discord commands
	 */
	public @NotNull YuiJDACommandFactory create(@NotNull CommandTree<Interaction> tree) {
		return new YuiJDACommandFactory(tree, definitionRegistry, fluctlightParser, defaultPermissions, texts);
	}
}
