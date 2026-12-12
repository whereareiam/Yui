package me.whereareiam.yui.assistant.config;

import lombok.RequiredArgsConstructor;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.yui.api.command.CommandDefaults;
import me.whereareiam.yui.api.config.ConfigReader;
import me.whereareiam.yui.api.model.command.CommandCooldown;
import me.whereareiam.yui.api.model.command.CommandDefinition;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.api.type.CommandCategory;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * The default of {@code /assistant sync}, which {@code commands.yml} may change: for operators, it fills an agent's
 * knowledge anew.
 */
@Component
@RequiredArgsConstructor
public class CommandsTemplate implements CommandDefaults {
	private final @NotNull ConfigReader reader;

	@Override
	public @NotNull Map<String, CommandDefinition> commands() {
		return Map.of("assistant-sync", CommandDefinition.builder()
				.enabled(true)
				.aliases(List.of("assistant sync"))
				.usage("{alias} <agent>")
				.category(CommandCategory.MODERATION)
				.cooldown(new CommandCooldown(false, Duration.ofSeconds(30), null))
				.requires(reader.parse("""
						- audience: operator
						- scope: guild
						""", Requirements.class))
				.build());
	}
}
