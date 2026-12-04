package me.whereareiam.yui.adapter.command.factory;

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
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ScheduledExecutorService;

/**
 * Makes Yui's command manager once JDA is ready, and wires its listener into JDA.
 *
 * <p>A {@code @Bean} method states the type it makes, so Spring can match beans by type without making this
 * manager first; a factory bean had to be made for that, and its collaborators pulled the database into a cycle.</p>
 */
@Slf4j
@Configuration(proxyBeanMethods = false)
public class CommandManagerConfiguration {
	@Bean
	public @NotNull JDA6CommandManager<Interaction> commandManager(
			@NotNull CommandPermissionPostprocessor permissionPostprocessor,
			@NotNull CommandCooldownPostprocessor cooldownPostprocessor,
			@NotNull FluctlightInteractionMapper fluctlightInteractionMapper,
			@NotNull ScheduledExecutorService scheduledExecutorService,
			@NotNull YuiCommandFactories commandFactories,
			@NotNull FluctlightParser fluctlightParser,
			@NotNull JDA jda
	) {
		log.debug("Creating YuiCommandManager with async execution coordinator");
		JDA6CommandManager<Interaction> commandManager = new YuiCommandManager(
				ExecutionCoordinator.asyncCoordinator(),
				fluctlightInteractionMapper,
				scheduledExecutorService,
				commandFactories,
				jda
		);

		commandManager.discordSettings().set(DiscordSetting.AUTO_REGISTER_SLASH_COMMANDS, true);
		commandManager.discordSettings().set(DiscordSetting.EPHEMERAL_ERROR_MESSAGES, true);
		commandManager.parserRegistry().registerParser(ParserDescriptor.of(fluctlightParser, Fluctlight.class));
		commandManager.registerCommandPostProcessor(permissionPostprocessor);
		commandManager.registerCommandPostProcessor(cooldownPostprocessor);

		jda.addEventListener(commandManager.createListener());

		return commandManager;
	}
}
