package me.whereareiam.yui.common.plugin.part;

import lombok.RequiredArgsConstructor;
import me.whereareiam.chassis.ExtensionContext;
import me.whereareiam.yui.api.command.CommandDefaults;
import me.whereareiam.yui.api.command.CommandService;
import me.whereareiam.yui.api.command.DefinitionProvider;
import me.whereareiam.yui.api.config.ConfigReader;
import me.whereareiam.yui.api.type.Source;
import me.whereareiam.yui.common.config.provider.command.CommandFile;
import me.whereareiam.yui.common.service.lifecycle.ReloadableRegistry;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationContext;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * A plugin's commands: its {@code plugins/<id>/commands.yml}, read over the defaults of its {@link CommandDefaults}
 * beans and again on each reload, and the commands of its context.
 */
@Component
@Order(4)
@RequiredArgsConstructor
class CommandsPart implements PluginPart {
	private final @NotNull CommandService commands;
	private final @NotNull ConfigReader reader;
	private final @NotNull ReloadableRegistry reloadables;

	@Override
	public AutoCloseable attach(ApplicationContext plugin, ExtensionContext extension) {
		String id = extension.descriptor().getId();
		Collection<CommandDefaults> defaults = plugin.getBeansOfType(CommandDefaults.class).values();

		// Posts still reads its own commands.yml; every other plugin only declares defaults.
		List<DefinitionProvider> providers = new ArrayList<>(plugin.getBeansOfType(DefinitionProvider.class).values());
		List<CommandFile> files = defaults.isEmpty()
				? List.of()
				: List.of(new CommandFile(id, Source.EXTERNAL, extension.dataFolder().resolve("commands"), defaults, reader));
		providers.addAll(files);

		files.forEach(reloadables::register);
		providers.forEach(commands::registerProvider);
		commands.register(plugin);

		return () -> {
			commands.unregisterByContext(plugin);
			providers.forEach(provider -> commands.unregisterProvider(provider.id()));
			files.forEach(reloadables::unregister);
		};
	}
}
