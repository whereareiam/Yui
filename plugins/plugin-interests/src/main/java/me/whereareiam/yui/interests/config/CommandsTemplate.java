package me.whereareiam.yui.interests.config;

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
 * The default of {@code /interests}, which {@code commands.yml} may change: for members who finished onboarding, it
 * changes their picks.
 */
@Component
@RequiredArgsConstructor
public class CommandsTemplate implements CommandDefaults {
	private final @NotNull ConfigReader reader;

	@Override
	public @NotNull Map<String, CommandDefinition> commands() {
		return Map.of("interests", CommandDefinition.builder()
				.enabled(true)
				.aliases(List.of("interests"))
				.usage("{alias}")
				.category(CommandCategory.UTILITY)
				.cooldown(new CommandCooldown(false, Duration.ofSeconds(5), null))
				.requires(reader.parse("- audience: onboarding:verified", Requirements.class))
				.build());
	}
}
