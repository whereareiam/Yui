package me.whereareiam.yui.adapter.command.parsing.definition;

import io.leangen.geantyref.TypeToken;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.adapter.command.manager.YuiCommandMetaKeys;
import me.whereareiam.yui.api.command.CommandTexts;
import org.incendo.cloud.Command;
import org.incendo.cloud.component.CommandComponent;
import org.incendo.cloud.description.Description;
import org.incendo.cloud.parser.ArgumentParser;
import org.incendo.cloud.parser.ParserDescriptor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A command parsed from its annotations, with what its definition says about it: the command each of its aliases
 * becomes is completed from here, with its arguments in the order of the usage, its definition's id and its texts.
 */
@RequiredArgsConstructor
final class DefinedCommand<S> {
	private final @NotNull CommandTexts texts;
	private final @NotNull String definitionId;
	private final @NotNull Command<S> parsedCommand;
	private final @NotNull List<UsageArgument> arguments;
	/**
	 * The command this one is a subcommand of, such as {@code yui} for {@code /yui reload}, or {@code null}.
	 */
	@Getter
	private final @Nullable String rootCommand;

	/**
	 * The description of the command's literals: the key of its description text.
	 */
	@NotNull Description description() {
		return Description.of(texts.description().getKey());
	}

	/**
	 * Adds the arguments, the definition's id and description and the parsed command's handler to a builder of one
	 * of the command's paths.
	 */
	@NotNull Command.Builder<S> complete(@NotNull Command.Builder<S> builder) {
		Command.Builder<S> completed = withArguments(builder);
		completed = completed.meta(YuiCommandMetaKeys.DEFINITION, definitionId);
		completed = completed.commandDescription(description());

		return completed.handler(ctx -> parsedCommand.commandExecutionHandler().executeFuture(ctx));
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private Command.Builder<S> withArguments(Command.Builder<S> builder) {
		Map<String, CommandComponent<S>> variables = variableComponents();
		for (UsageArgument argument : arguments) {
			CommandComponent<S> component = variables.get(argument.getName());
			if (component == null) continue;

			CommandComponent.Builder<?, ?> componentBuilder = componentBuilder(component);
			if (argument.isRequired()) {
				builder = builder.required((CommandComponent.Builder) componentBuilder);
				continue;
			}

			builder = builder.optional((CommandComponent.Builder) componentBuilder);
		}

		return builder;
	}

	// A copy of a parsed argument, described by the text the definition gives it.
	@SuppressWarnings({"rawtypes", "unchecked"})
	private CommandComponent.Builder<?, ?> componentBuilder(CommandComponent<S> component) {
		ArgumentParser rawParser = component.parser();
		TypeToken rawValueType = component.valueType();
		ParserDescriptor parserDescriptor = ParserDescriptor.of(rawParser, rawValueType);

		return CommandComponent.builder()
				.name(component.name())
				.parser(parserDescriptor)
				.description(Description.of(texts.variable(component.name()).getKey()))
				.suggestionProvider(component.suggestionProvider());
	}

	// The parsed command's arguments, by name.
	private Map<String, CommandComponent<S>> variableComponents() {
		Map<String, CommandComponent<S>> map = new HashMap<>();
		for (CommandComponent<S> component : parsedCommand.components())
			if (component.type() != CommandComponent.ComponentType.LITERAL)
				map.put(component.name(), component);

		return map;
	}
}
