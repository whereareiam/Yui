package me.whereareiam.yui.api.model.command;

import lombok.Builder;
import lombok.Getter;
import lombok.Singular;
import lombok.extern.jackson.Jacksonized;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.yui.api.type.CommandCategory;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * One command as {@code commands.yml} declares it: whether it is on, the words that call it, its arguments, its
 * place in {@code /help}, its cooldown and who may use it. Commands written in code take their syntax from it;
 * a plugin offers its commands' defaults through a provider of {@link me.whereareiam.yui.api.model.config.Commands}.
 */
@Getter
@Builder
@Jacksonized
public class CommandDefinition {
	private final boolean enabled;

	@Singular(ignoreNullCollections = true)
	private final @NotNull List<String> aliases;

	/**
	 * The command's arguments ({@code {alias} <user> [reason]}); their descriptions, like the command's, are texts
	 * ({@link me.whereareiam.yui.api.command.CommandTexts}).
	 */
	private final @Nullable String usage;
	private final @Nullable CommandCategory category;
	private final @Nullable CommandCooldown cooldown;

	/**
	 * Who may use the command, in Conditia's form; an absent list lets everyone.
	 */
	@Builder.Default
	private final @NotNull Requirements requires = Requirements.none();

	/**
	 * Whether {@code /help} leaves the command out.
	 */
	private final boolean hide;
}
