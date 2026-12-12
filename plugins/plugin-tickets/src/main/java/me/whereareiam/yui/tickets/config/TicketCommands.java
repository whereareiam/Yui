package me.whereareiam.yui.tickets.config;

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
 * The defaults of {@code commands.yml}: {@code /ticket}, which opens a ticket from any channel of the server, and
 * {@code /solved}, with which a helper asks in a ticket whether it is solved.
 */
@Component
@RequiredArgsConstructor
public class TicketCommands implements CommandDefaults {
	private final @NotNull ConfigReader reader;

	@Override
	public @NotNull Map<String, CommandDefinition> commands() {
		return Map.of(
				"ticket", CommandDefinition.builder()
						.enabled(true)
						.aliases(List.of("ticket"))
						.usage("{alias}")
						.category(CommandCategory.UTILITY)
						.cooldown(new CommandCooldown(false, Duration.ofSeconds(10), null))
						.requires(reader.parse("- scope: guild", Requirements.class))
						.build(),
				"solved", CommandDefinition.builder()
						.enabled(true)
						.aliases(List.of("solved"))
						.usage("{alias}")
						.category(CommandCategory.UTILITY)
						.cooldown(new CommandCooldown(false, Duration.ofSeconds(30), null))
						.requires(reader.parse("""
								- scope: guild
								- channel-type: [thread]
								""", Requirements.class))
						.build()
		);
	}
}
