package me.whereareiam.yui.common.config.provider.command;

import me.whereareiam.yui.api.command.DefinitionProvider;
import me.whereareiam.yui.api.model.command.CommandDefinition;
import me.whereareiam.yui.api.model.config.Commands;
import me.whereareiam.yui.api.type.Source;
import me.whereareiam.yui.common.config.provider.DefaultConfigProvider;
import me.whereareiam.yui.common.config.template.CommandsTemplate;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Reads {@code commands.yml}, the settings of Yui's own commands (whether each is on, who may use it, its cooldown),
 * and hands them to the command adapter as the {@code internal} source of command definitions, beside those plugins
 * provide.
 */
@Component
@DependsOn("atlasProvider")
public class CommandsProvider extends DefaultConfigProvider<Commands> implements DefinitionProvider {
	@Autowired
	private CommandsTemplate template;

	@Override
	protected Commands load() {
		return read("commands", template.supply(new Commands()));
	}

	@Override
	public Class<Commands> getObjectType() {
		return Commands.class;
	}

	@Override
	public @NotNull String id() {
		return "internal";
	}

	@Override
	public @NotNull Source source() {
		return Source.INTERNAL;
	}

	@Override
	public @NotNull Map<String, CommandDefinition> definitions() {
		return this.get().getCommands();
	}
}
