package me.whereareiam.yui.adapter.command.permission;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.adapter.command.definition.CommandDefinitionRegistry;
import me.whereareiam.yui.adapter.command.manager.YuiCommandMetaKeys;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.exception.command.CooldownActiveException;
import me.whereareiam.yui.api.exception.command.RequirementFailedException;
import me.whereareiam.yui.api.model.command.CommandDefinition;
import me.whereareiam.yui.api.permission.RequirementChecks;
import net.dv8tion.jda.api.events.interaction.command.GenericCommandInteractionEvent;
import org.incendo.cloud.Command;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Lets a use of a command run: its {@code requires:} must hold for the member who uses it, where and how, and then its
 * {@code cooldown} must allow the use, which starts the wait; commands of one {@code cooldown.group} share it. A use
 * that may not run fails with {@link RequirementFailedException} or {@link CooldownActiveException}, and only a use
 * that may run starts a cooldown. Nothing here waits on Discord.
 */
@Component
@RequiredArgsConstructor
public class CommandAdmission {
	private final @NotNull CommandDefinitionRegistry definitions;
	private final @NotNull CommandPlaces places;
	private final @NotNull RequirementChecks checks;
	private final @NotNull CommandCooldowns cooldowns;

	/**
	 * @param command     the command used
	 * @param interaction who used it, where and how
	 * @return completes when the use may run; fails with why it may not
	 */
	public @NotNull CompletableFuture<Void> admit(@NotNull Command<?> command, @NotNull Interaction interaction) {
		Optional<String> id = command.commandMeta().optional(YuiCommandMetaKeys.DEFINITION);
		Optional<CommandDefinition> definition = id.flatMap(definitions::get);
		if (definition.isEmpty()) return CompletableFuture.completedFuture(null);

		return requirements(id.get(), definition.get(), interaction)
				.thenRun(() -> cooldowns.start(interaction.getFluctlight().getId(), id.get(), definition.get().getCooldown()));
	}

	private CompletableFuture<Void> requirements(String id, CommandDefinition definition, Interaction interaction) {
		GenericCommandInteractionEvent event = interaction.getInteractionEvent();
		if (event == null) return CompletableFuture.completedFuture(null);

		return checks.check(places.place(id, definition), event).thenAccept(verdict -> {
			if (!verdict.passed()) throw new RequirementFailedException(id, verdict);
		});
	}
}
