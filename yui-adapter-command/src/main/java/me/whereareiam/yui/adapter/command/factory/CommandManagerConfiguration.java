package me.whereareiam.yui.adapter.command.factory;

import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.adapter.command.fluctlight.FluctlightInteractionMapper;
import me.whereareiam.yui.adapter.command.fluctlight.FluctlightParser;
import me.whereareiam.yui.adapter.command.manager.YuiCommandManager;
import me.whereareiam.yui.adapter.command.permission.CommandAdmission;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.scheduler.Scheduler;
import me.whereareiam.yui.api.service.HomeGuild;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.hooks.EventListener;
import org.incendo.cloud.discord.jda6.JDA6CommandManager;
import org.incendo.cloud.discord.slash.DiscordSetting;
import org.incendo.cloud.parser.ParserDescriptor;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Makes Yui's command manager once JDA is ready, and offers its listener, which Yui attaches with its other listeners.
 *
 * <p>A {@code @Bean} method states the type it makes, so Spring can match beans by type without making this
 * manager first; a factory bean had to be made for that, and its collaborators pulled the database into a cycle.</p>
 */
@Slf4j
@Configuration(proxyBeanMethods = false)
public class CommandManagerConfiguration {
	@Bean
	public @NotNull JDA6CommandManager<Interaction> commandManager(
			@NotNull CommandAdmission admission,
			@NotNull FluctlightInteractionMapper fluctlightInteractionMapper,
			@NotNull Scheduler scheduler,
			@NotNull YuiCommandFactories commandFactories,
			@NotNull FluctlightParser fluctlightParser,
			@NotNull HomeGuild home
	) {
		log.debug("Creating YuiCommandManager with async execution coordinator");
		JDA6CommandManager<Interaction> commandManager = new YuiCommandManager(
				fluctlightInteractionMapper,
				scheduler,
				commandFactories,
				admission,
				home
		);

		commandManager.discordSettings().set(DiscordSetting.AUTO_REGISTER_SLASH_COMMANDS, true);
		commandManager.discordSettings().set(DiscordSetting.EPHEMERAL_ERROR_MESSAGES, true);
		commandManager.parserRegistry().registerParser(ParserDescriptor.of(fluctlightParser, Fluctlight.class));


		return commandManager;
	}

	@Bean
	public @NotNull EventListener commandListener(@NotNull JDA6CommandManager<Interaction> commandManager) {
		return commandManager.createListener();
	}
}
