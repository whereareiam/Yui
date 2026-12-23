package me.whereareiam.yui.api.command.model;

import lombok.Value;
import me.whereareiam.yui.api.command.CommandTexts;
import org.jetbrains.annotations.NotNull;

/**
 * A command as Yui shows it to members, in {@code /help} for example.
 */
@Value
public class ListedCommand {
	/**
	 * Its id in {@code commands.yml}, such as {@code update-check}.
	 */
	@NotNull String id;

	/**
	 * What a member types to use it, without the slash and its arguments, such as {@code yui update}.
	 */
	@NotNull String path;

	@NotNull CommandDefinition definition;

	/**
	 * The messages that describe it.
	 */
	@NotNull CommandTexts texts;
}
