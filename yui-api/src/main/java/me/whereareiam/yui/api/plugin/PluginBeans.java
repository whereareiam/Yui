package me.whereareiam.yui.api.plugin;

import me.whereareiam.chassis.ExtensionContext;
import me.whereareiam.yui.api.Constants;
import me.whereareiam.yui.api.authority.ChannelAccess;
import me.whereareiam.yui.api.authority.PluginChannelAccess;
import me.whereareiam.yui.api.component.LanguagePicker;
import me.whereareiam.yui.api.component.PluginLanguagePicker;
import me.whereareiam.yui.api.config.ConfigPath;
import me.whereareiam.yui.api.deadline.Deadlines;
import me.whereareiam.yui.api.deadline.PluginDeadlines;
import me.whereareiam.yui.api.deadline.prompt.PluginPrompts;
import me.whereareiam.yui.api.deadline.prompt.Prompts;
import me.whereareiam.yui.api.panel.PanelService;
import me.whereareiam.yui.api.panel.PluginPanelService;
import me.whereareiam.yui.api.scheduler.Scheduler;
import me.whereareiam.yui.api.service.InteractionService;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

/**
 * What a plugin's context holds of its own: Yui's services as the plugin uses them, under its id. Its
 * {@link Scheduler} is closed with the context, so the plugin's jobs stop with it.
 */
@Configuration(proxyBeanMethods = false)
public class PluginBeans {
	/**
	 * @return where the plugin's configuration lies, {@code plugins/<id>/} in the shared folder and the server's own
	 */
	@Bean
	@Primary
	public ConfigPath pluginFiles(ExtensionContext extension, ApplicationContext plugin) {
		ConfigPath server = plugin.getParent().getBean(ConfigPath.class);

		return server.resolve(Constants.Structure.pluginsDir).resolve(extension.descriptor().getId());
	}

	@Bean
	@Primary
	public InteractionService pluginInteractions(ExtensionContext extension, ApplicationContext plugin) {
		InteractionService yui = plugin.getParent().getBean(InteractionService.class);

		return new PluginInteractionService(extension.descriptor().getId(), yui);
	}

	@Bean
	@Primary
	public ChannelAccess pluginChannelAccess(ExtensionContext extension, ApplicationContext plugin) {
		ChannelAccess yui = plugin.getParent().getBean(ChannelAccess.class);

		return new PluginChannelAccess(extension.descriptor().getId(), yui);
	}

	@Bean
	@Primary
	public LanguagePicker pluginLanguagePicker(ExtensionContext extension, ApplicationContext plugin) {
		LanguagePicker yui = plugin.getParent().getBean(LanguagePicker.class);

		return new PluginLanguagePicker(extension.descriptor().getId(), yui);
	}

	@Primary
	@Bean(destroyMethod = "close")
	public Scheduler.Scope pluginScheduler(ExtensionContext extension, ApplicationContext plugin) {
		Scheduler yui = plugin.getParent().getBean(Scheduler.class);

		return yui.scope(extension.descriptor().getId());
	}

	@Bean
	@Primary
	public PluginDeadlines pluginDeadlines(ExtensionContext extension, ApplicationContext plugin) {
		Deadlines yui = plugin.getParent().getBean(Deadlines.class);

		return new PluginDeadlines(extension.descriptor().getId(), yui);
	}

	@Bean
	@Primary
	public Prompts pluginPrompts(PluginDeadlines deadlines, ApplicationContext plugin) {
		Prompts yui = plugin.getParent().getBean(Prompts.class);

		return new PluginPrompts(deadlines, yui);
	}

	@Bean
	@Primary
	public PanelService pluginPanels(ExtensionContext extension, ApplicationContext plugin) {
		PanelService yui = plugin.getParent().getBean(PanelService.class);

		return new PluginPanelService(extension.descriptor().getId(), yui);
	}
}
