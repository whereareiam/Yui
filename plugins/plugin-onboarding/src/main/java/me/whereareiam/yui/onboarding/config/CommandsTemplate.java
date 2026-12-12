package me.whereareiam.yui.onboarding.config;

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
 * The default of {@code /verify <user>}, which {@code commands.yml} may change: for moderators, it starts onboarding
 * by hand.
 */
@Component
@RequiredArgsConstructor
public class CommandsTemplate implements CommandDefaults {
	private final @NotNull ConfigReader reader;

	@Override
	public @NotNull Map<String, CommandDefinition> commands() {
		return Map.of("verify", CommandDefinition.builder()
				.enabled(true)
				.aliases(List.of("verify"))
				.usage("{command} {alias} <user>")
				.category(CommandCategory.ADMINISTRATION)
				.cooldown(new CommandCooldown(false, Duration.ofSeconds(10), null))
				.requires(reader.parse("- audience: moderator", Requirements.class))
				.build());
	}
}
