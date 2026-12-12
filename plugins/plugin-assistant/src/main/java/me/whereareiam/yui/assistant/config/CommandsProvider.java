package me.whereareiam.yui.assistant.config;

import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.yui.api.command.DefinitionProvider;
import me.whereareiam.yui.api.config.PluginConfigProvider;
import me.whereareiam.yui.api.model.command.CommandCooldown;
import me.whereareiam.yui.api.model.command.CommandDefinition;
import me.whereareiam.yui.api.model.config.Commands;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.api.type.CommandCategory;
import me.whereareiam.yui.api.type.Source;
import me.whereareiam.yui.assistant.Assistant;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Reads {@code commands.yml}: {@code /assistant sync}, which fills an agent's knowledge anew, for operators.
 */
@Component
public class CommandsProvider extends PluginConfigProvider<Commands> implements DefinitionProvider {
	@Override
	protected Commands load() {
		Commands defaults = new Commands();
		defaults.getCommands().put("assistant-sync", CommandDefinition.builder()
				.enabled(true)
				.aliases(List.of("assistant sync"))
				.usage("{alias} <agent>")
				.category(CommandCategory.MODERATION)
				.cooldown(new CommandCooldown(false, Duration.ofSeconds(30), null))
				.requires(getReader().parse("""
						- audience: operator
						- scope: guild
						""", Requirements.class))
				.build());

		return read("commands", defaults);
	}

	@Override
	public Class<Commands> getObjectType() {
		return Commands.class;
	}

	@Override
	public @NotNull String id() {
		return Assistant.ID;
	}

	@Override
	public @NotNull Source source() {
		return Source.EXTERNAL;
	}

	@Override
	public @NotNull Map<String, CommandDefinition> definitions() {
		return get().getCommands();
	}
}
