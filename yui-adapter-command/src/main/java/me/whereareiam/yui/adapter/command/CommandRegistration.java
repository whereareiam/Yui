package me.whereareiam.yui.adapter.command;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.adapter.command.definition.CommandDefinitionRegistry;
import me.whereareiam.yui.adapter.command.definition.DefinitionProviderRegistry;
import me.whereareiam.yui.adapter.command.definition.ProvidedDefinition;
import me.whereareiam.yui.adapter.command.parsing.definition.CommandDefinitionParser;
import me.whereareiam.yui.adapter.command.permission.CommandPlaces;
import me.whereareiam.yui.adapter.command.registration.AnnotationCommandRegistrar;
import me.whereareiam.yui.adapter.command.registration.CommandScanner;
import me.whereareiam.yui.api.annotation.command.Definition;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.command.model.CommandDefinition;
import org.incendo.cloud.discord.jda6.JDA6CommandManager;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.context.ApplicationContext;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.stereotype.Component;
import org.springframework.util.ReflectionUtils;

import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Registers command containers with the definitions every provider gives at that moment, and tracks the definitions
 * of a context's containers so they can be unregistered with it.
 */
@Slf4j
@Component
@RequiredArgsConstructor
class CommandRegistration {
	private final @NotNull JDA6CommandManager<Interaction> commandManager;
	private final @NotNull CommandDefinitionRegistry definitionRegistry;
	private final @NotNull DefinitionProviderRegistry definitionProviderRegistry;
	private final @NotNull CommandScanner commandScanner;
	private final @NotNull CommandPlaces places;

	private AnnotationCommandRegistrar<Interaction> registrar;

	/**
	 * Registers the command containers among a context's beans, tracks their definitions by it and binds each definition's
	 * {@code requires:}. A definition that cannot be bound fails the registration, so a plugin's fails that plugin's
	 * start, and Yui's own stops Yui, with the path of the line at fault.
	 */
	void register(@NotNull ApplicationContext context, @NotNull Collection<?> beans) {
		DefinitionSnapshot snapshot = buildSnapshot();
		Collection<Object> containers = commandScanner.findCommands(beans);
		log.debug("Registering {} command containers for context {}", containers.size(), context.getId());

		registerContainers(snapshot, containers);

		for (Object container : containers) {
			Set<String> definitionIds = extractDefinitionIds(container.getClass());
			log.debug("Container {} has definition IDs: {}", container.getClass().getSimpleName(), definitionIds);
			definitionIds.forEach(id -> {
				definitionRegistry.trackDefinition(context, id);
				definitionRegistry.get(id).ifPresent(definition -> places.place(id, definition));
				log.debug("Tracked definition: {}", id);
			});
		}
	}

	/**
	 * Registers the commands of the given containers.
	 */
	void register(@NotNull Collection<Object> containers) {
		registerContainers(buildSnapshot(), containers);
	}

	private AnnotationCommandRegistrar<Interaction> registrar() {
		if (registrar == null) {
			CommandDefinitionParser<Interaction> definitionParser =
					new CommandDefinitionParser<>(commandManager, definitionRegistry::texts);
			this.registrar = new AnnotationCommandRegistrar<>(definitionParser, Interaction.class, _ -> null);
		}

		return registrar;
	}

	// The ids of the @Definition on the class and on the methods it declares, which Spring hands over.
	private Set<String> extractDefinitionIds(Class<?> targetClass) {
		Set<String> definitionIds = new HashSet<>();

		Definition classDefinition = AnnotationUtils.findAnnotation(targetClass, Definition.class);
		if (classDefinition != null) definitionIds.add(classDefinition.value());

		ReflectionUtils.doWithLocalMethods(targetClass, method -> {
			Definition methodDefinition = AnnotationUtils.findAnnotation(method, Definition.class);
			if (methodDefinition != null) definitionIds.add(methodDefinition.value());
		});

		return definitionIds;
	}

	private void registerContainers(DefinitionSnapshot snapshot, Collection<Object> containers) {
		if (containers == null || containers.isEmpty()) return;

		AnnotationCommandRegistrar<Interaction> reg = registrar();
		reg.setDefinitionLookup(snapshot.definitions()::get);
		reg.register(snapshot.rootAlias(), containers.toArray());
	}

	// The definitions every provider gives now, kept in the registry with the provider they came from.
	private DefinitionSnapshot buildSnapshot() {
		Map<String, CommandDefinition> mergedDefinitions = new LinkedHashMap<>();
		for (Map.Entry<String, ProvidedDefinition> entry : definitionProviderRegistry.merged().entrySet()) {
			mergedDefinitions.put(entry.getKey(), entry.getValue().getDefinition());
			definitionRegistry.put(entry.getKey(), entry.getValue());
		}

		String rootAlias = selectRootAlias(mergedDefinitions);

		return new DefinitionSnapshot(Map.copyOf(mergedDefinitions), rootAlias);
	}

	private @Nullable String selectRootAlias(Map<String, CommandDefinition> definitions) {
		CommandDefinition main = definitions.get("main");
		if (main == null || !main.isEnabled()) return null;

		return firstNonBlankAlias(main.getAliases());
	}

	private @Nullable String firstNonBlankAlias(@Nullable List<String> aliases) {
		if (aliases == null) return null;

		for (String alias : aliases) {
			if (alias == null) continue;

			String trimmed = alias.trim();
			if (!trimmed.isEmpty()) return trimmed;
		}

		return null;
	}

	private record DefinitionSnapshot(Map<String, CommandDefinition> definitions, @Nullable String rootAlias) {}
}
