package me.whereareiam.yui.common.config.provider.command;

import me.whereareiam.yui.api.Reloadable;
import me.whereareiam.yui.api.command.CommandDefaults;
import me.whereareiam.yui.api.command.DefinitionProvider;
import me.whereareiam.yui.api.config.ConfigPath;
import me.whereareiam.yui.api.config.ConfigReader;
import me.whereareiam.yui.api.model.command.CommandDefinition;
import me.whereareiam.yui.api.model.config.Commands;
import me.whereareiam.yui.api.type.Source;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * The {@code commands.yml} of one context, Yui's or a plugin's, read over the defaults its {@link CommandDefaults}
 * beans declare, as the source of that context's command definitions. It reads the file when the definitions are
 * first asked for and again on each reload; the file is never written.
 */
public class CommandFile implements DefinitionProvider, Reloadable {
	private final @NotNull String id;
	private final @NotNull Source source;
	private final @NotNull ConfigPath file;
	private final @NotNull List<CommandDefaults> defaults;
	private final @NotNull ConfigReader reader;
	private volatile Map<String, CommandDefinition> definitions;

	/**
	 * @param id       the source's id, {@link me.whereareiam.yui.api.command.CommandTexts#CORE} or the plugin's id
	 * @param source   whether the commands are Yui's or a plugin's
	 * @param file     the file, without its extension
	 * @param defaults the context's defaults
	 * @param reader   the reader of Yui's configuration
	 */
	public CommandFile(
			@NotNull String id,
			@NotNull Source source,
			@NotNull ConfigPath file,
			@NotNull Collection<CommandDefaults> defaults,
			@NotNull ConfigReader reader
	) {
		this.id = id;
		this.source = source;
		this.file = file;
		this.defaults = List.copyOf(defaults);
		this.reader = reader;
	}

	@Override
	public @NotNull String id() {
		return id;
	}

	@Override
	public @NotNull Source source() {
		return source;
	}

	/**
	 * @return the definitions by command id, the file's over the defaults
	 * @throws IllegalStateException when two defaults define the same command
	 */
	@Override
	public @NotNull Map<String, CommandDefinition> definitions() {
		Map<String, CommandDefinition> read = definitions;
		if (read != null) return read;

		reload();

		return definitions;
	}

	@Override
	public void reload() {
		definitions = Map.copyOf(reader.read(file, defaults()).getCommands());
	}

	@Override
	public @NotNull Stage stage() {
		return Stage.FILE;
	}

	private Commands defaults() {
		Commands commands = new Commands();
		for (CommandDefaults declared : defaults)
			declared.commands().forEach((command, definition) -> {
				if (commands.getCommands().putIfAbsent(command, definition) != null)
					throw new IllegalStateException("Two defaults of " + id + " define the command " + command);
			});

		return commands;
	}
}
