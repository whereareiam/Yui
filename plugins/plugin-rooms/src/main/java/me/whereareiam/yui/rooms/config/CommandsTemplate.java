package me.whereareiam.yui.rooms.config;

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
 * The default of {@code /room [preset]}, which {@code commands.yml} may change: for every member in the server, it shows
 * their room's panel or opens a room.
 */
@Component
@RequiredArgsConstructor
public class CommandsTemplate implements CommandDefaults {
	private final @NotNull ConfigReader reader;

	@Override
	public @NotNull Map<String, CommandDefinition> commands() {
		return Map.of("room", CommandDefinition.builder()
				.enabled(true)
				.aliases(List.of("room"))
				.usage("{alias} [preset]")
				.category(CommandCategory.UTILITY)
				.cooldown(new CommandCooldown(false, Duration.ofSeconds(3), null))
				.requires(reader.parse("- scope: guild", Requirements.class))
				.build());
	}
}
