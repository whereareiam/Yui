package me.whereareiam.yui.api.command;

import me.whereareiam.yui.api.command.exception.CommandException;
import me.whereareiam.yui.api.command.exception.ExceptionResponse;
import me.whereareiam.yui.api.command.model.CommandDefinition;
import me.whereareiam.yui.api.command.model.ListedCommand;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import net.dv8tion.jda.api.entities.Message;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationContext;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * Registers Yui's and its plugins' commands with Discord and removes them again: the command containers of a Spring
 * context (beans whose methods carry {@code @Command}), the definitions of {@code commands.yml} that name and guard
 * them, read over the {@link CommandDefaults} of each context and supplied as {@link DefinitionProvider}s, and the
 * handlers that answer a {@link CommandException}. Yui registers a plugin's context when the plugin starts and
 * unregisters it when the plugin stops.
 */
@SuppressWarnings("unused")
public interface CommandService {
	/**
	 * Registers the command containers among beans of a Spring {@link ApplicationContext}, tracked by that context. Yui
	 * passes every bean of its own context and, as a plugin starts, the plugin's own beans, never those its dependencies
	 * hand it, so a dependency's commands stay its own.
	 * <p>
	 * A command container is any bean whose concrete class is annotated with
	 * {@code @me.whereareiam.yui.api.annotation.command.Command} at the type level or on a method it declares.
	 * Method-level annotations are discovered by the underlying annotation parser.
	 *
	 * @param context the context the beans belong to, by which {@link #unregisterByContext} takes them out again
	 * @param beans   the beans among which the containers are
	 */
	void register(@NotNull ApplicationContext context, @NotNull Collection<?> beans);

	/**
	 * Register a command container by its class, resolved from Yui's Spring context. A class no bean of the context
	 * has registers nothing.
	 */
	void register(@NotNull Class<?> commandClass);

	/**
	 * Registers the definitions of a plugin's source; Yui registers each running plugin's {@code commands.yml}, read
	 * over its {@link CommandDefaults}, as the plugin starts.
	 */
	void registerProvider(@NotNull DefinitionProvider provider);

	/**
	 * Registers an exception handler for a custom {@link CommandException}.
	 * <p>
	 * The handler function receives the exception and should return an {@link ExceptionResponse}
	 * that defines what message or embed to send to the fluctlight.
	 * <p>
	 * If no handler is registered, the exception's {@link CommandException#createResponse(Interaction, TextService, Embeds)}
	 * method will be used instead.
	 * <p>
	 * Example:
	 * <pre>{@code
	 * commandService.registerExceptionHandler(
	 *     RequirementFailedException.class,
	 *     exception -> {
	 *         // Custom logic to create response
	 *         return ExceptionResponse.message("Requirements not met!");
	 *     }
	 * );
	 * }</pre>
	 *
	 * @param exceptionType The exception type to handle
	 * @param handler       The handler function that creates a response from the exception
	 * @param <T>           The exception type
	 */
	<T extends CommandException> void registerExceptionHandler(
			@NotNull Class<T> exceptionType,
			@NotNull Function<T, ExceptionResponse> handler
	);

	/**
	 * Remove a {@link CommandDefinition} from the registry by its id.
	 * <p>
	 * This affects future registrations that rely on this definition. Existing
	 * commands may remain registered until a rebuild or restart.
	 */
	void unregisterByDefinitionId(@NotNull String definitionId);

	/**
	 * Remove any registered definitions whose primary (first) alias matches the given {@code alias}.
	 * <p>
	 * This is a best-effort helper for unregistration by fluctlight-facing command name.
	 */
	void unregisterByAlias(@NotNull String alias);

	/**
	 * Unregister an external provider by its source id.
	 */
	void unregisterProvider(@NotNull String sourceId);

	/**
	 * Unregister all commands associated with the given ApplicationContext.
	 * <p>
	 * This is primarily used when disabling plugins to clean up their commands.
	 * Only commands that were registered via {@link #register(ApplicationContext, Collection)} for
	 * the given context will be unregistered.
	 *
	 * @param context the application context whose commands should be unregistered
	 */
	void unregisterByContext(@NotNull ApplicationContext context);

	/**
	 * Returns the number of commands currently registered with the underlying command manager.
	 */
	int getCommandCount();

	/**
	 * Returns an immutable view of all {@link CommandDefinition} instances that have been
	 * registered programmatically through this service.
	 */
	@NotNull Map<String, CommandDefinition> getDefinitions();

	/**
	 * The commands Yui shows to members, as {@code /help} lists them: those that are on, not hidden and in a category
	 * members see, of Yui and every running plugin.
	 *
	 * @return the commands, by what a member types
	 */
	@NotNull List<ListedCommand> listed();

	/**
	 * Whether the author of a message may use a command where they wrote it: its {@code requires:} hold for them. It
	 * starts no cooldown and never waits on Discord.
	 *
	 * @param id      the command's id
	 * @param message the message
	 * @return completes with whether they may; false for a command that is unknown or off, and fails when Discord could
	 * not say whether the author is a member
	 */
	@NotNull CompletableFuture<Boolean> mayUse(@NotNull String id, @NotNull Message message);

	/**
	 * @param id a command's id
	 * @return the keys of its texts: description, example and arguments, under its provider's id
	 */
	@NotNull CommandTexts texts(@NotNull String id);
}
