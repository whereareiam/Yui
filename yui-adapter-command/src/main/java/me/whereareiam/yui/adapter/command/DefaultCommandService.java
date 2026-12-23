package me.whereareiam.yui.adapter.command;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.adapter.command.definition.CommandDefinitionRegistry;
import me.whereareiam.yui.adapter.command.definition.DefinitionProviderRegistry;
import me.whereareiam.yui.adapter.command.exception.DefaultExceptionHandlerRegistry;
import me.whereareiam.yui.adapter.command.registration.CommandScanner;
import me.whereareiam.yui.api.command.CommandService;
import me.whereareiam.yui.api.command.CommandTexts;
import me.whereareiam.yui.api.command.DefinitionProvider;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.command.exception.CommandException;
import me.whereareiam.yui.api.command.exception.ExceptionResponse;
import me.whereareiam.yui.api.command.model.CommandDefinition;
import me.whereareiam.yui.api.command.model.ListedCommand;
import me.whereareiam.yui.api.type.Source;
import net.dv8tion.jda.api.entities.Message;
import org.incendo.cloud.discord.jda6.JDA6CommandManager;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationListener;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/**
 * Yui's {@link CommandService}: the one door through which Yui and plugins register and unregister commands, their
 * definition providers and their exception handlers.
 * <p>
 * It routes each call to the part that owns it: {@link CommandRegistration} registers command containers with the
 * definitions of the moment, {@link CommandUnregistration} takes commands out again, also when a context closes.
 */
@Service
@RequiredArgsConstructor
public class DefaultCommandService implements CommandService, ApplicationListener<ContextClosedEvent> {
	private final @NotNull JDA6CommandManager<Interaction> commandManager;
	private final @NotNull CommandDefinitionRegistry definitionRegistry;
	private final @NotNull DefinitionProviderRegistry definitionProviderRegistry;
	private final @NotNull CommandScanner commandScanner;
	private final @NotNull DefaultExceptionHandlerRegistry exceptionHandlerRegistry;
	private final @NotNull CommandRegistration registration;
	private final @NotNull CommandUnregistration unregistration;
	private final @NotNull CommandListing listing;

	@Override
	public void register(@NotNull ApplicationContext context, @NotNull Collection<?> beans) {
		registration.register(context, beans);
	}

	@Override
	public void registerProvider(@NotNull DefinitionProvider provider) {
		definitionProviderRegistry.addExternalProvider(provider);
	}

	@Override
	public void register(@NotNull Class<?> commandClass) {
		commandScanner.findCommand(commandClass).ifPresent(command -> registration.register(List.of(command)));
	}

	@Override
	public <T extends CommandException> void registerExceptionHandler(
			@NotNull Class<T> exceptionType,
			@NotNull Function<T, ExceptionResponse> handler
	) {
		exceptionHandlerRegistry.register(exceptionType, handler);
	}

	@Override
	public void unregisterByDefinitionId(@NotNull String definitionId) {
		unregistration.unregisterByDefinitionId(definitionId);
	}

	@Override
	public void unregisterByAlias(@NotNull String alias) {
		unregistration.unregisterByAlias(alias);
	}

	@Override
	public void unregisterProvider(@NotNull String id) {
		definitionProviderRegistry.removeExternalProvider(id);
		definitionRegistry.removeBySource(id, Source.EXTERNAL);
	}

	@Override
	public void onApplicationEvent(@NotNull ContextClosedEvent event) {
		unregistration.unregisterClosed(event.getApplicationContext());
	}

	@Override
	public void unregisterByContext(@NotNull ApplicationContext context) {
		unregistration.unregisterByContext(context);
	}

	@Override
	public int getCommandCount() {
		return commandManager.commands().size();
	}

	@Override
	public @NotNull Map<String, CommandDefinition> getDefinitions() {
		return definitionRegistry.getAll();
	}

	@Override
	public @NotNull List<ListedCommand> listed() {
		return listing.listed();
	}

	@Override
	public @NotNull CompletableFuture<Boolean> mayUse(@NotNull String id, @NotNull Message message) {
		return listing.mayUse(id, message);
	}

	@Override
	public @NotNull CommandTexts texts(@NotNull String id) {
		return definitionRegistry.texts(id);
	}
}
