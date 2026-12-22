package me.whereareiam.yui.adapter.command.manager;

import io.leangen.geantyref.TypeToken;
import lombok.Getter;
import me.whereareiam.yui.adapter.command.factory.YuiCommandFactories;
import me.whereareiam.yui.adapter.command.permission.CommandAdmission;
import me.whereareiam.yui.adapter.command.registration.JDARegistrationHandler;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.scheduler.Scheduler;
import me.whereareiam.yui.api.service.HomeGuild;
import org.incendo.cloud.CloudCapability;
import org.incendo.cloud.Command;
import org.incendo.cloud.CommandManager;
import org.incendo.cloud.discord.jda6.JDA6CommandManager;
import org.incendo.cloud.discord.jda6.JDAInteraction;
import org.incendo.cloud.execution.CommandExecutionHandler;
import org.incendo.cloud.execution.ExecutionCoordinator;
import org.jetbrains.annotations.NotNull;

import java.lang.reflect.Type;

/**
 * Extension of {@link JDA6CommandManager} that uses {@link Interaction} as the sender type.
 * <p>
 * This enables proper root command deletion support for Yui by installing a custom
 * {@code CommandRegistrationHandler} and registering the {@link CloudCapability.StandardCapabilities#ROOT_COMMAND_DELETION}
 * capability.
 * <p>
 * Also installs a custom {@link org.incendo.cloud.discord.jda6.JDACommandFactory} that
 * adds multilanguage support for Discord commands based on CommandDefinition translations.
 * <p>
 * Every command it registers runs only once {@link CommandAdmission} lets the use run: Cloud's postprocessors cannot
 * wait for a result, so the admission goes before the command's own handler instead, and what refuses the use fails
 * the handler's future with its {@link me.whereareiam.yui.api.exception.command.CommandException}.
 */
@Getter
public final class YuiCommandManager extends JDA6CommandManager<Interaction> {
	private final @NotNull CommandAdmission admission;

	/**
	 * Makes the manager, which runs commands asynchronously.
	 */
	public YuiCommandManager(
			final @NotNull JDAInteraction.InteractionMapper<Interaction> senderMapper,
			final @NotNull Scheduler scheduler,
			final @NotNull YuiCommandFactories commandFactories,
			final @NotNull CommandAdmission admission,
			final @NotNull HomeGuild home
	) {
		super(ExecutionCoordinator.asyncCoordinator(), senderMapper);
		this.admission = admission;

		// Enable root command deletion support and install a registration type
		// that can react when Cloud deletes root commands.
		this.registerCapability(CloudCapability.StandardCapabilities.ROOT_COMMAND_DELETION);
		this.commandRegistrationHandler(new JDARegistrationHandler(scheduler, this, home));

		// Install custom command factory with multilanguage support
		this.commandFactory(commandFactories.create(this.commandTree()));
	}

	@Override
	public @NotNull CommandManager<Interaction> command(final @NotNull Command<? extends Interaction> command) {
		return super.command(admitted(command));
	}

	// The command again, with a handler that runs its own once the admission lets the use run.
	private <C extends Interaction> Command<C> admitted(Command<C> command) {
		CommandExecutionHandler<C> handler = command.commandExecutionHandler();
		CommandExecutionHandler.FutureCommandExecutionHandler<C> admitted = context -> admission.admit(command, context.sender())
				.thenCompose(done -> handler.executeFuture(context));
		Type sender = command.senderType().map(TypeToken::getType).orElse(null);

		return new Command<>(command.components(), admitted, sender, command.commandPermission(), command.commandMeta(),
				command.commandDescription());
	}
}
