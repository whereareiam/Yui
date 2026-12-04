package me.whereareiam.yui.adapter.command;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.adapter.command.definition.CommandDefinitionRegistry;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.model.command.CommandDefinition;
import org.incendo.cloud.CloudCapability;
import org.incendo.cloud.discord.jda6.JDA6CommandManager;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Takes commands out of the command manager and their definitions out of the registry: by definition, by alias, and
 * all of a context's when it closes.
 */
@Slf4j
@Component
@RequiredArgsConstructor
class CommandUnregistration {
	private final @NotNull JDA6CommandManager<Interaction> commandManager;
	private final @NotNull CommandDefinitionRegistry definitionRegistry;

	/**
	 * Deletes the root commands of a definition's aliases and forgets the definition.
	 */
	void unregisterByDefinitionId(@NotNull String definitionId) {
		definitionRegistry.get(definitionId).ifPresent(definition -> deleteRootCommands(definition, definitionId));

		definitionRegistry.removeById(definitionId);
		log.debug("Unregistered command definition '{}'", definitionId);
	}

	/**
	 * Deletes the root command of an alias and forgets the definitions it is the first alias of.
	 */
	void unregisterByAlias(@NotNull String alias) {
		try {
			commandManager.deleteRootCommand(alias);
		} catch (CloudCapability.CloudCapabilityMissingException e) {
			log.warn("Failed to delete root command for alias '{}'", alias, e);
		}

		definitionRegistry.removeByAlias(alias);
		log.debug("Requested unregistration by alias '{}'", alias);
	}

	/**
	 * Unregisters the commands of a closed context and of every tracked context below it.
	 */
	void unregisterClosed(@NotNull ApplicationContext closed) {
		log.debug("Context closed, unregistering commands for context {}", closed.getId());

		for (ApplicationContext ctx : definitionRegistry.trackedContexts())
			if (isSameOrChildContext(ctx, closed))
				unregisterByContext(ctx);
	}

	/**
	 * Deletes the root commands of every definition a context tracks, then forgets the definitions and the context.
	 */
	void unregisterByContext(@NotNull ApplicationContext context) {
		Set<String> trackedIds = definitionRegistry.getDefinitionIdsByContext(context);
		if (trackedIds.isEmpty()) {
			log.debug("No commands to unregister for context");
			return;
		}

		DefinitionNamespace namespace = DefinitionNamespace.of(context);
		for (String trackedId : trackedIds) {
			String definitionId = namespace.unqualify(trackedId);
			definitionRegistry.get(definitionId).ifPresent(definition -> deleteRootCommands(definition, definitionId));
		}

		definitionRegistry.removeByContext(context);
		log.debug("Unregistered {} command definitions from context", trackedIds.size());
	}

	private void deleteRootCommands(CommandDefinition definition, String definitionId) {
		if (definition.getAliases() == null) return;

		definition.getAliases().forEach(alias -> {
			try {
				commandManager.deleteRootCommand(alias);
				log.debug("Deleted command '{}' from definition '{}'", alias, definitionId);
			} catch (CloudCapability.CloudCapabilityMissingException e) {
				log.warn("Failed to delete root command '{}' for definition '{}'", alias, definitionId, e);
			}
		});
	}

	private boolean isSameOrChildContext(ApplicationContext candidate, ApplicationContext parent) {
		if (candidate == parent) return true;

		ApplicationContext current = candidate.getParent();
		while (current != null) {
			if (current == parent) return true;

			current = current.getParent();
		}

		return false;
	}
}
