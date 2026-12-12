package me.whereareiam.yui.api.command;

import me.whereareiam.yui.api.model.command.CommandDefinition;
import me.whereareiam.yui.api.type.Source;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

/**
 * Supplies the command definitions of one source to the command adapter: Yui makes one for its own
 * {@code commands.yml} and one for each running plugin's, read over the context's {@link CommandDefaults}. A plugin
 * declares defaults instead of supplying definitions itself.
 */
public interface DefinitionProvider {
	/**
	 * Identifier of the source: {@link CommandTexts#CORE} for Yui's, the plugin's id for a plugin's.
	 */
	@NotNull String id();

	@NotNull Source source();

	@NotNull Map<String, CommandDefinition> definitions();
}
