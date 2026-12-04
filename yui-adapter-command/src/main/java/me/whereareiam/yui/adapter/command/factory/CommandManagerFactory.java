package me.whereareiam.yui.adapter.command.factory;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.adapter.command.fluctlight.FluctlightInteractionMapper;
import me.whereareiam.yui.adapter.command.fluctlight.FluctlightParser;
import me.whereareiam.yui.adapter.command.manager.YuiCommandManager;
import me.whereareiam.yui.adapter.command.permission.CommandCooldownPostprocessor;
import me.whereareiam.yui.adapter.command.permission.CommandPermissionPostprocessor;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.model.Fluctlight;
import net.dv8tion.jda.api.JDA;
import org.incendo.cloud.discord.jda6.JDA6CommandManager;
import org.incendo.cloud.discord.slash.DiscordSetting;
import org.incendo.cloud.execution.ExecutionCoordinator;
import org.incendo.cloud.parser.ParserDescriptor;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.FactoryBean;
import org.springframework.stereotype.Component;

import java.util.concurrent.ScheduledExecutorService;

/**
 * FactoryBean for creating and configuring the JDA6CommandManager.
 * <p>
 * This ensures proper lifecycle order: JDA must be ready before
 * the command manager is created, and the listener is wired into JDA
 * during bean creation.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CommandManagerFactory implements FactoryBean<JDA6CommandManager<Interaction>> {
	private final @NotNull CommandPermissionPostprocessor permissionPostprocessor;
	private final @NotNull CommandCooldownPostprocessor cooldownPostprocessor;
	private final @NotNull FluctlightInteractionMapper fluctlightInteractionMapper;
	private final @NotNull ScheduledExecutorService scheduledExecutorService;
	private final @NotNull YuiCommandFactories commandFactories;
	private final @NotNull FluctlightParser fluctlightParser;
	private final @NotNull JDA jda;

	private JDA6CommandManager<Interaction> commandManager;

	@Override
	public JDA6CommandManager<Interaction> getObject() {
		if (commandManager == null) {
			log.debug("Creating YuiCommandManager with async execution coordinator");

			commandManager = new YuiCommandManager(
					ExecutionCoordinator.asyncCoordinator(),
					fluctlightInteractionMapper,
					scheduledExecutorService,
					commandFactories,
					jda
			);

			// Configure Discord settings
			commandManager.discordSettings().set(DiscordSetting.AUTO_REGISTER_SLASH_COMMANDS, true);
			commandManager.discordSettings().set(DiscordSetting.EPHEMERAL_ERROR_MESSAGES, true);

			// Register Fluctlight parser for user arguments
			commandManager.parserRegistry().registerParser(ParserDescriptor.of(fluctlightParser, Fluctlight.class));

			// Register global command postprocessors (runs after parsing, can access command meta)
			commandManager.registerCommandPostProcessor(permissionPostprocessor);
			commandManager.registerCommandPostProcessor(cooldownPostprocessor);

			// Wire the command listener into JDA
			log.debug("Registering command listener with JDA");
			jda.addEventListener(commandManager.createListener());
		}

		return commandManager;
	}

	@Override
	public Class<?> getObjectType() {
		return JDA6CommandManager.class;
	}
}
