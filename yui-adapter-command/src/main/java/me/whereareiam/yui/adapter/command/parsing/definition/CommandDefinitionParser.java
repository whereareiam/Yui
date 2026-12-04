package me.whereareiam.yui.adapter.command.parsing.definition;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.adapter.command.parsing.annotation.YuiAnnotationParser;
import me.whereareiam.yui.api.command.CommandTexts;
import me.whereareiam.yui.api.model.command.CommandDefinition;
import org.incendo.cloud.Command;
import org.incendo.cloud.CommandManager;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.function.Function;

/**
 * Applies overrides from {@link CommandDefinition} to Cloud commands.
 * <p>
 * Takes a parsed command from {@link YuiAnnotationParser}
 * and applies CommandDefinition overrides (aliases, descriptions, usage) to create the final command builders.
 *
 * @param <S> sender type
 */
@RequiredArgsConstructor
public final class CommandDefinitionParser<S> {
	/**
	 * The manager commands are built with.
	 */
	@Getter
	private final @NotNull CommandManager<S> commandManager;

	/**
	 * The keys of a command's texts, by its id.
	 */
	private final @NotNull Function<String, CommandTexts> texts;

	/**
	 * A parser for Yui's own commands, whose texts are under {@code commands.}.
	 */
	public CommandDefinitionParser(@NotNull CommandManager<S> commandManager) {
		this(commandManager, id -> CommandTexts.of(CommandTexts.CORE, id));
	}

	/**
	 * Applies CommandDefinition overrides to the parsed command and returns command builders
	 * for all aliases defined in the definition.
	 *
	 * @param definition     the command definition with overrides
	 * @param definitionId   the ID of the definition
	 * @param parsedCommand  the command parsed from annotations
	 * @param rootCommand    optional root command (e.g., "yui" for "/yui reload")
	 * @return list of command builders with definition overrides applied
	 */
	public @NotNull List<Command.Builder<S>> applyOverrides(
			@NotNull CommandDefinition definition,
			@NotNull String definitionId,
			@NotNull Command<S> parsedCommand,
			@Nullable String rootCommand
	) {
		if (!definition.isEnabled()) return List.of();

		List<String> aliases = sanitizeAliases(definition.getAliases());
		if (aliases.isEmpty()) throw new IllegalArgumentException("Command must define at least one alias");

		List<UsageArgument> arguments = UsageArgument.parse(definition.getUsage());
		DefinedCommand<S> command = new DefinedCommand<>(texts.apply(definitionId), definitionId, parsedCommand, arguments, rootCommand);
		AliasStructure structure = analyzeAliases(aliases);
		CommandPaths<S> paths = new CommandPaths<>(commandManager);

		List<Command.Builder<S>> builders = new ArrayList<>();
		builders.addAll(paths.build(command, structure.singleWord()));
		builders.addAll(paths.build(command, structure.multiWord()));

		return builders;
	}

	/**
	 * Sanitizes and validates aliases from the definition.
	 */
	private List<String> sanitizeAliases(@Nullable List<String> aliases) {
		if (aliases == null || aliases.isEmpty()) return Collections.emptyList();

		LinkedHashSet<String> sanitized = new LinkedHashSet<>();
		for (String alias : aliases) {
			if (alias == null) continue;

			String trimmed = alias.trim();
			if (trimmed.isEmpty()) continue;

			sanitized.add(trimmed);
		}

		return new ArrayList<>(sanitized);
	}

	/**
	 * Analyzes aliases and groups them by structure (single-word vs multi-word).
	 */
	private AliasStructure analyzeAliases(List<String> aliases) {
		List<String> singleWord = new ArrayList<>();
		List<String> multiWord = new ArrayList<>();

		for (String alias : aliases)
			(alias.contains(" ") ? multiWord : singleWord).add(alias);

		return new AliasStructure(singleWord, multiWord);
	}

	/**
	 * Groups aliases by their structure.
	 */
	private record AliasStructure(List<String> singleWord, List<String> multiWord) {}
}
