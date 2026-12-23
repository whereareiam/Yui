package me.whereareiam.yui.example.config;

import me.whereareiam.yui.api.command.CommandDefaults;
import me.whereareiam.yui.api.command.model.CommandCooldown;
import me.whereareiam.yui.api.command.model.CommandDefinition;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.api.type.CommandCategory;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * The default of {@code /hello}, which {@code commands.yml} may rename, restrict or switch off.
 */
@Component
public class CommandsTemplate implements CommandDefaults {
	@Override
	public @NotNull Map<String, CommandDefinition> commands() {
		return Map.of("hello", CommandDefinition.builder()
				.enabled(true)
				.aliases(List.of("hello"))
				.usage("{alias}")
				.category(CommandCategory.FUN)
				.cooldown(new CommandCooldown(true, Duration.ofSeconds(5), null))
				.build());
	}
}
