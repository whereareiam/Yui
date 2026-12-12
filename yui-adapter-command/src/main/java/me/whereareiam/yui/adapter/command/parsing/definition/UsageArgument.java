package me.whereareiam.yui.adapter.command.parsing.definition;

import lombok.Value;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * One argument a command's usage names, such as {@code <user>} in {@code {command} {alias} <user>}.
 * <p>
 * {@link CommandDefinitionParser} adds a command's arguments in the order and with the requirement its usage gives
 * them, and the checks of Yui's own texts read the arguments to find the text each one needs.
 */
@Value
public class UsageArgument {
	/**
	 * The argument's name, without its brackets and dots.
	 */
	@NotNull String name;

	/**
	 * Whether the usage writes it as {@code <name>}; an optional one is {@code [name]}.
	 */
	boolean required;

	/**
	 * Whether its name ends in {@code ...}, so it takes the rest of the input.
	 */
	boolean greedy;

	/**
	 * The arguments a usage names, in order: {@code <name>} is required, {@code [name]} optional and a name ending in
	 * {@code ...} greedy; {@code {command}} and {@code {alias}} are no arguments.
	 *
	 * @param usage a command's usage in {@code commands.yml}, such as {@code {command} {alias} <user>}
	 * @return its arguments
	 */
	public static @NotNull List<UsageArgument> parse(@Nullable String usage) {
		if (usage == null || usage.isBlank()) return Collections.emptyList();

		List<UsageArgument> arguments = new ArrayList<>();
		for (String token : usage.split("\\s+"))
			of(token).ifPresent(arguments::add);

		return arguments;
	}

	// The argument one word of a usage names, if it names one.
	private static Optional<UsageArgument> of(String token) {
		if (token.isBlank() || (token.startsWith("{") && token.endsWith("}"))) return Optional.empty();

		boolean required = token.startsWith("<") && token.endsWith(">");
		boolean optional = token.startsWith("[") && token.endsWith("]");
		if (!required && !optional) return Optional.empty();

		String cleaned = token.substring(1, token.length() - 1).trim();
		boolean greedy = cleaned.endsWith("...");
		if (greedy) cleaned = cleaned.substring(0, cleaned.length() - 3);
		if (cleaned.isEmpty()) return Optional.empty();

		return Optional.of(new UsageArgument(cleaned, required, greedy));
	}
}
