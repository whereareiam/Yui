package me.whereareiam.yui.api.command;

import me.whereareiam.yui.api.command.exception.CommandException;
import me.whereareiam.yui.api.command.exception.ExceptionResponse;
import me.whereareiam.yui.api.command.model.CommandDefinition;
import me.whereareiam.yui.api.command.model.ListedCommand;
import net.dv8tion.jda.api.entities.Message;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationContext;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * A {@link CommandService} over the commands a test gives it, each open to everyone or to nobody. It registers nothing.
 */
public final class FixedCommandService implements CommandService {
	private final Map<String, Boolean> commands = new TreeMap<>();

	/**
	 * Adds a command, whose id is what a member types and whose texts are its own.
	 *
	 * @param id  the command's id
	 * @param may whether anyone may use it
	 * @return this service
	 */
	public @NotNull FixedCommandService with(@NotNull String id, boolean may) {
		commands.put(id, may);

		return this;
	}

	@Override
	public @NotNull List<ListedCommand> listed() {
		return commands.keySet().stream().map(id -> new ListedCommand(id, id, definition(id), texts(id))).toList();
	}

	@Override
	public @NotNull CompletableFuture<Boolean> mayUse(@NotNull String id, @NotNull Message message) {
		return CompletableFuture.completedFuture(commands.getOrDefault(id, false));
	}

	@Override
	public int getCommandCount() {
		return commands.size();
	}

	@Override
	public @NotNull Map<String, CommandDefinition> getDefinitions() {
		Map<String, CommandDefinition> definitions = new LinkedHashMap<>();
		commands.keySet().forEach(id -> definitions.put(id, definition(id)));

		return definitions;
	}

	@Override
	public @NotNull CommandTexts texts(@NotNull String id) {
		return CommandTexts.of(CommandTexts.CORE, id);
	}

	@Override
	public void register(@NotNull ApplicationContext context, @NotNull Collection<?> beans) {
	}

	@Override
	public void register(@NotNull Class<?> commandClass) {
	}

	@Override
	public void registerProvider(@NotNull DefinitionProvider provider) {
	}

	@Override
	public <T extends CommandException> void registerExceptionHandler(@NotNull Class<T> exceptionType,
																	  @NotNull Function<T, ExceptionResponse> handler) {
	}

	@Override
	public void unregisterByDefinitionId(@NotNull String definitionId) {
	}

	@Override
	public void unregisterByAlias(@NotNull String alias) {
	}

	@Override
	public void unregisterProvider(@NotNull String sourceId) {
	}

	@Override
	public void unregisterByContext(@NotNull ApplicationContext context) {
	}

	private static CommandDefinition definition(String id) {
		return CommandDefinition.builder().enabled(true).alias(id).build();
	}
}
