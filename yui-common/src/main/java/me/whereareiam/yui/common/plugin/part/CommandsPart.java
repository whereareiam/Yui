package me.whereareiam.yui.common.plugin.part;

import lombok.RequiredArgsConstructor;
import me.whereareiam.chassis.ExtensionContext;
import me.whereareiam.yui.api.command.CommandDefaults;
import me.whereareiam.yui.api.command.CommandService;
import me.whereareiam.yui.api.config.ConfigReader;
import me.whereareiam.yui.api.type.Source;
import me.whereareiam.yui.common.config.provider.command.CommandFile;
import me.whereareiam.yui.common.plugin.PluginContexts;
import me.whereareiam.yui.common.service.lifecycle.ReloadableRegistry;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationContext;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;

/**
 * A plugin's commands: its {@code plugins/<id>/commands.yml}, read over the defaults of its {@link CommandDefaults}
 * beans and again on each reload, and its command containers. Only the plugin's own beans count, not those its
 * dependencies hand it.
 */
@Component
@Order(4)
@RequiredArgsConstructor
class CommandsPart implements PluginPart {
	private final @NotNull CommandService commands;
	private final @NotNull ConfigReader reader;
	private final @NotNull ReloadableRegistry reloadables;
	private final @NotNull PluginContexts contexts;

	@Override
	public AutoCloseable attach(ApplicationContext plugin, ExtensionContext extension) {
		String id = extension.descriptor().getId();
		Collection<CommandDefaults> defaults = contexts.ownBeans(plugin, extension, CommandDefaults.class);

		List<CommandFile> files = defaults.isEmpty()
				? List.of()
				: List.of(new CommandFile(id, Source.EXTERNAL, extension.dataFolder().resolve("commands"), defaults, reader));

		files.forEach(reloadables::register);
		files.forEach(commands::registerProvider);
		commands.register(plugin, contexts.ownBeans(plugin, extension, Object.class));

		return () -> {
			commands.unregisterByContext(plugin);
			files.forEach(file -> commands.unregisterProvider(file.id()));
			files.forEach(reloadables::unregister);
		};
	}
}
