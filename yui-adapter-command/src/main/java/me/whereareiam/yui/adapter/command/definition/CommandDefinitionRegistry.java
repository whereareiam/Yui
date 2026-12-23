package me.whereareiam.yui.adapter.command.definition;

import me.whereareiam.yui.api.command.CommandTexts;
import me.whereareiam.yui.api.command.model.CommandDefinition;
import me.whereareiam.yui.api.type.Source;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * In-memory registry for {@link CommandDefinition} instances, tracking their source and containers.
 */
@Component
public class CommandDefinitionRegistry {
	// The id of the root command.
	private static final String MAIN = "main";

	private final Map<String, ProvidedDefinition> definitions = new ConcurrentHashMap<>();
	private final Map<ApplicationContext, Set<String>> definitionIdsByContext = new ConcurrentHashMap<>();

	/**
	 * @param id a command's id
	 * @return the keys of its texts, under its provider's id
	 */
	public @NotNull CommandTexts texts(@NotNull String id) {
		ProvidedDefinition provided = definitions.get(id);

		return CommandTexts.of(provided == null ? CommandTexts.CORE : provided.getProviderId(), id);
	}

	public @NotNull Optional<CommandDefinition> get(@NotNull String id) {
		return Optional.ofNullable(definitions.get(id)).map(ProvidedDefinition::getDefinition);
	}

	/**
	 * The command that a command stands below, such as {@code yui} of {@code /yui reload}: the first alias of {@code main},
	 * for a command whose usage starts from {@code {command}}.
	 *
	 * @param definition a command's definition
	 * @return the root command's name, or empty when the command stands on its own or {@code main} is off
	 */
	public @NotNull Optional<String> root(@NotNull CommandDefinition definition) {
		if (definition.getUsage() == null || !definition.getUsage().contains("{command}")) return Optional.empty();

		return get(MAIN).filter(CommandDefinition::isEnabled)
				.flatMap(main -> main.getAliases().stream().map(String::trim).filter(alias -> !alias.isEmpty()).findFirst());
	}

	/**
	 * Returns the contexts that currently have tracked command definitions.
	 */
	public @NotNull Set<ApplicationContext> trackedContexts() {
		return Set.copyOf(definitionIdsByContext.keySet());
	}

	public @NotNull Map<String, CommandDefinition> getAll() {
		return Collections.unmodifiableMap(definitions.entrySet().stream()
				.collect(Collectors.toMap(Map.Entry::getKey, e -> e.getValue().getDefinition())));
	}

	/**
	 * Keeps a command's definition, replacing the one it had.
	 *
	 * @param id       the command's id
	 * @param provided its definition and the provider it came from
	 */
	public void put(@NotNull String id, @NotNull ProvidedDefinition provided) {
		definitions.put(id, provided);
	}

	/**
	 * Associate a definition ID with an ApplicationContext for tracking.
	 * This allows proper cleanup when a plugin context is disabled.
	 *
	 * @param context the application context
	 * @param definitionId the definition ID to track
	 */
	public void trackDefinition(@NotNull ApplicationContext context, @NotNull String definitionId) {
		definitionIdsByContext.computeIfAbsent(context, _ -> ConcurrentHashMap.newKeySet()).add(definitionId);
	}

	/**
	 * Get all definition IDs associated with a specific context.
	 *
	 * @param context the application context
	 * @return unmodifiable set of definition IDs, or empty set if none found
	 */
	public @NotNull Set<String> getDefinitionIdsByContext(@NotNull ApplicationContext context) {
		Set<String> ids = definitionIdsByContext.get(context);
		return ids != null ? Set.copyOf(ids) : Set.of();
	}

	/**
	 * Remove all definitions associated with a specific context.
	 *
	 * @param context the application context
	 * @return the set of definition IDs that were removed
	 */
	public @NotNull Set<String> removeByContext(@NotNull ApplicationContext context) {
		Set<String> ids = definitionIdsByContext.remove(context);
		if (ids != null) {
			ids.forEach(definitions::remove);
			return Set.copyOf(ids);
		}

		return Set.of();
	}

	public void removeById(@NotNull String id) {
		definitions.remove(id);
		// Also remove from context tracking
		definitionIdsByContext.values().forEach(set -> set.remove(id));
	}

	public void removeByAlias(@NotNull String alias) {
		definitions.entrySet().removeIf(entry -> {
			CommandDefinition def = entry.getValue().getDefinition();
			boolean matches = def.getAliases() != null && !def.getAliases().isEmpty()
					&& alias.equals(def.getAliases().getFirst());

			if (matches) {
				String id = entry.getKey();
				definitionIdsByContext.values().forEach(set -> set.remove(id));
			}
			return matches;
		});
	}

	public void removeBySource(@NotNull String id, @NotNull Source source) {
		definitions.entrySet().removeIf(entry -> {
			boolean matches = entry.getValue().getSource() == source && id.equals(entry.getValue().getProviderId());
			if (matches) {
				String defId = entry.getKey();
				definitionIdsByContext.values().forEach(set -> set.remove(defId));
			}

			return matches;
		});
	}
}
