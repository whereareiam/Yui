package me.whereareiam.yui.adapter.command.permission;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.adapter.command.definition.CommandDefinitionRegistry;
import me.whereareiam.yui.adapter.command.manager.YuiCommandMetaKeys;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.exception.command.CooldownActiveException;
import me.whereareiam.yui.api.limit.Allowance;
import me.whereareiam.yui.api.limit.Limit;
import me.whereareiam.yui.api.limit.Limits;
import me.whereareiam.yui.api.model.command.CommandCooldown;
import me.whereareiam.yui.api.model.command.CommandDefinition;
import org.incendo.cloud.execution.postprocessor.CommandPostprocessingContext;
import org.incendo.cloud.execution.postprocessor.CommandPostprocessor;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.util.Optional;

/**
 * Holds a member back from using a command again before its {@code cooldown.duration} has passed; commands of one
 * {@code cooldown.group} share the wait. The wait is a cooldown of {@link Limits} kept in memory, bucket
 * {@code command:<group>}. Runs after the requirements, so only a use that may run starts a cooldown.
 */
@Component
@RequiredArgsConstructor
public class CommandCooldownPostprocessor implements CommandPostprocessor<Interaction> {
	private final @NotNull CommandDefinitionRegistry definitions;
	private final @NotNull Limits limits;
	private final @NotNull Clock clock;

	@Override
	public void accept(@NotNull CommandPostprocessingContext<Interaction> context) {
		Optional<String> id = context.command().commandMeta().optional(YuiCommandMetaKeys.DEFINITION);
		Optional<CommandCooldown> cooldown = id.flatMap(definitions::get).map(CommandDefinition::getCooldown)
				.filter(CommandCooldown::isEnabled);
		if (cooldown.isEmpty()) return;

		start(context.commandContext().sender().getFluctlight().getId(), id.get(), cooldown.get());
	}

	void start(long member, String command, CommandCooldown cooldown) {
		if (cooldown.getDuration() == null || cooldown.getDuration().getSeconds() <= 0) return;

		String group = cooldown.getGroup() == null || cooldown.getGroup().isBlank() ? command : cooldown.getGroup();
		Limit limit = Limit.cooldown("command:" + group, Duration.ofSeconds(cooldown.getDuration().getSeconds()));
		if (limits.take(limit, member) instanceof Allowance.Waiting waiting)
			throw new CooldownActiveException(waiting.secondsLeft(clock.instant()));
	}
}
