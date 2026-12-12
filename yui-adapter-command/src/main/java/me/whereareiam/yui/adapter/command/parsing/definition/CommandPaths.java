package me.whereareiam.yui.adapter.command.parsing.definition;

import lombok.RequiredArgsConstructor;
import org.incendo.cloud.Command;
import org.incendo.cloud.CommandManager;
import org.incendo.cloud.description.Description;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * Turns a command's aliases into the literal paths it is registered under: one command for each single-word alias,
 * and for multi-word aliases one command per shared prefix, the last words its alternatives.
 */
@RequiredArgsConstructor
final class CommandPaths<S> {
	private final @NotNull CommandManager<S> commandManager;

	/**
	 * Builds the commands of one group of aliases, all single-word or all multi-word.
	 */
	@NotNull List<Command.Builder<S>> build(@NotNull DefinedCommand<S> command, @NotNull List<String> aliases) {
		if (aliases.isEmpty()) return List.of();

		if (aliases.stream().noneMatch(alias -> alias.contains(" "))) {
			List<Command.Builder<S>> builders = new ArrayList<>();
			for (String alias : aliases)
				builders.add(command.complete(aliasPath(alias, command)));

			return builders;
		}

		List<Command.Builder<S>> builders = new ArrayList<>();
		for (Map.Entry<List<String>, List<String>> entry : groupByPrefix(aliases).entrySet()) {
			List<String> prefix = entry.getKey();
			List<String> suffixes = distinct(entry.getValue());
			if (prefix.isEmpty() || suffixes.isEmpty()) continue;

			Command.Builder<S> builder = prefixPath(prefix, command).literal(
					suffixes.getFirst(),
					command.description(),
					suffixes.stream().skip(1).toArray(String[]::new)
			);
			builders.add(command.complete(builder));
		}

		return builders;
	}

	// The path of the words a group of multi-word aliases shares.
	private Command.Builder<S> prefixPath(List<String> prefixParts, DefinedCommand<S> command) {
		Description componentDescription = command.description();
		String rootCommand = command.getRootCommand();

		if (rootCommand != null) return belowRoot(rootCommand, prefixParts, componentDescription);

		if (prefixParts.isEmpty()) throw new IllegalArgumentException("Prefix parts cannot be empty");

		Command.Builder<S> builder = commandManager.commandBuilder(prefixParts.getFirst(), componentDescription);
		for (int i = 1; i < prefixParts.size(); i++)
			builder = builder.literal(prefixParts.get(i));

		return builder;
	}

	// Multi-word aliases by their prefix, all words but the last.
	private Map<List<String>, List<String>> groupByPrefix(List<String> multiWordAliases) {
		Map<List<String>, List<String>> grouped = new LinkedHashMap<>();

		for (String alias : multiWordAliases) {
			List<String> parts = splitAlias(alias);
			if (parts.size() < 2) continue;

			List<String> prefix = List.copyOf(parts.subList(0, parts.size() - 1));
			String suffix = parts.getLast();
			if (suffix.isBlank()) continue;

			grouped.computeIfAbsent(prefix, _ -> new ArrayList<>()).add(suffix);
		}

		return grouped;
	}

	// A list without its repeats, in its order.
	private List<String> distinct(List<String> in) {
		if (in.isEmpty()) return in;

		return new ArrayList<>(new LinkedHashSet<>(in));
	}

	// The path of one single-word alias, below the root command when there is one.
	private Command.Builder<S> aliasPath(String alias, DefinedCommand<S> command) {
		List<String> aliasParts = splitAlias(alias);
		Description componentDescription = command.description();
		String rootCommand = command.getRootCommand();

		if (rootCommand != null) return belowRoot(rootCommand, aliasParts, componentDescription);

		if (aliasParts.isEmpty()) throw new IllegalArgumentException("Alias cannot be empty");

		return commandManager.commandBuilder(
				aliasParts.getFirst(),
				componentDescription,
				aliasParts.stream().skip(1).toArray(String[]::new)
		);
	}

	// The words of a path below the root command, the first one described.
	private Command.Builder<S> belowRoot(String rootCommand, List<String> parts, Description description) {
		Command.Builder<S> builder = commandManager.commandBuilder(rootCommand);
		if (parts.isEmpty()) return builder;

		builder = builder.literal(parts.getFirst(), description);
		for (int i = 1; i < parts.size(); i++)
			builder = builder.literal(parts.get(i));

		return builder;
	}

	private List<String> splitAlias(String alias) {
		return List.of(alias.trim().split("\\s+"));
	}
}
