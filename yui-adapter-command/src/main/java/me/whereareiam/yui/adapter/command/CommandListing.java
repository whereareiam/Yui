package me.whereareiam.yui.adapter.command;

import lombok.RequiredArgsConstructor;
import me.whereareiam.conditia.result.Verdict;
import me.whereareiam.yui.adapter.command.definition.CommandDefinitionRegistry;
import me.whereareiam.yui.adapter.command.permission.CommandPlaces;
import me.whereareiam.yui.api.command.model.CommandDefinition;
import me.whereareiam.yui.api.command.model.ListedCommand;
import me.whereareiam.yui.api.permission.RequirementChecks;
import me.whereareiam.yui.api.type.CommandCategory;
import net.dv8tion.jda.api.entities.Message;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * The commands Yui shows to members, and whether the author of a message may use one. A command that is off, hidden or
 * without a category members see is not shown.
 */
@Component
@RequiredArgsConstructor
class CommandListing {
	private final @NotNull CommandDefinitionRegistry definitions;
	private final @NotNull CommandPlaces places;
	private final @NotNull RequirementChecks checks;

	/**
	 * @return the commands shown, by what a member types
	 */
	@NotNull List<ListedCommand> listed() {
		return definitions.getAll().entrySet().stream()
				.filter(entry -> shown(entry.getValue()))
				.map(entry -> listed(entry.getKey(), entry.getValue()))
				.sorted(Comparator.comparing(ListedCommand::getPath))
				.toList();
	}

	/**
	 * Checks a command's {@code requires:} for the author of a message, where it was written; no cooldown starts.
	 *
	 * @param id      the command's id
	 * @param message the message
	 * @return completes with whether its author may use the command there; false for a command that is unknown or off
	 */
	@NotNull CompletableFuture<Boolean> mayUse(@NotNull String id, @NotNull Message message) {
		Optional<CommandDefinition> definition = definitions.get(id).filter(CommandDefinition::isEnabled);
		if (definition.isEmpty()) return CompletableFuture.completedFuture(false);

		return checks.check(places.place(id, definition.get()), message).thenApply(Verdict::passed);
	}

	private static boolean shown(CommandDefinition definition) {
		return definition.isEnabled() && !definition.isHide() && !definition.getAliases().isEmpty()
				&& definition.getCategory() != null && definition.getCategory() != CommandCategory.NONE;
	}

	private ListedCommand listed(String id, CommandDefinition definition) {
		String alias = definition.getAliases().getFirst().trim();
		String path = definitions.root(definition).map(root -> root + " " + alias).orElse(alias);

		return new ListedCommand(id, path, definition, definitions.texts(id));
	}
}
