package me.whereareiam.yui.adapter.command.factory;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.adapter.command.definition.CommandDefinitionRegistry;
import me.whereareiam.yui.adapter.command.manager.YuiCommandMetaKeys;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.model.command.CommandDefinition;
import org.incendo.cloud.component.CommandComponent;
import org.incendo.cloud.internal.CommandNode;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The definitions of the commands below one root node of the command tree, by the literal path of each command.
 */
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
final class PathDefinitions {
	private final @NotNull Map<List<String>, CommandDefinition> definitionsByPath;

	/**
	 * Collects the definitions of the commands below a root node.
	 */
	static @NotNull PathDefinitions of(@NotNull CommandNode<Interaction> rootNode, @NotNull CommandDefinitionRegistry definitionRegistry) {
		Map<List<String>, CommandDefinition> map = new LinkedHashMap<>();
		collect(rootNode, new ArrayList<>(), map, definitionRegistry);

		return new PathDefinitions(map);
	}

	/**
	 * The definition of the command at a literal path, or else of the first command below it.
	 */
	@Nullable CommandDefinition at(@NotNull List<String> literalPath) {
		CommandDefinition direct = definitionsByPath.get(literalPath);
		if (direct != null) return direct;

		for (Map.Entry<List<String>, CommandDefinition> entry : definitionsByPath.entrySet()) {
			List<String> candidatePath = entry.getKey();
			if (candidatePath.size() < literalPath.size()) continue;
			if (candidatePath.subList(0, literalPath.size()).equals(literalPath)) return entry.getValue();
		}

		return null;
	}

	private static void collect(
			CommandNode<Interaction> node,
			List<String> literalPath,
			Map<List<String>, CommandDefinition> map,
			CommandDefinitionRegistry definitionRegistry
	) {
		CommandComponent<Interaction> component = node.component();
		if (component != null && component.type() == CommandComponent.ComponentType.LITERAL)
			literalPath.add(component.name());

		CommandDefinition definition = definition(node, definitionRegistry);
		if (definition != null) map.put(List.copyOf(literalPath), definition);

		for (CommandNode<Interaction> child : node.children())
			collect(child, new ArrayList<>(literalPath), map, definitionRegistry);
	}

	// The definition of the node's command, when it has one.
	private static @Nullable CommandDefinition definition(CommandNode<Interaction> node, CommandDefinitionRegistry definitionRegistry) {
		if (node.command() == null) return null;

		String definitionId = node.command().commandMeta()
				.optional(YuiCommandMetaKeys.DEFINITION)
				.orElse(null);
		if (definitionId == null) return null;

		return definitionRegistry.get(definitionId).orElse(null);
	}
}
