package me.whereareiam.yui.common.plugin;

import me.whereareiam.chassis.ExtensionContext;
import me.whereareiam.chassis.adapter.spring.SpringExtensionFactory;
import me.whereareiam.chassis.model.ExtensionDescriptor;
import me.whereareiam.chassis.service.Services;
import me.whereareiam.yui.api.config.ConfigPath;
import me.whereareiam.yui.api.plugin.PluginRegistrations;
import me.whereareiam.yui.common.plugin.part.PluginPart;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationContext;
import org.springframework.context.support.GenericApplicationContext;

import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Plugins for the tests of a plugin part, made the way Yui makes them: each a Spring context of Chassis's
 * {@link SpringExtensionFactory} beneath a context of Yui, holding the beans its dependencies export, and attached to
 * the part under test while it starts. A plugin's main class is a {@code @Configuration} that imports
 * {@link me.whereareiam.yui.api.plugin.PluginAttachment}, as {@code @Plugin} does.
 */
public final class PluginStage implements AutoCloseable {
	private final GenericApplicationContext yui = new GenericApplicationContext();
	private final SpringExtensionFactory factory = new SpringExtensionFactory(yui);
	private final Map<String, ApplicationContext> contexts = new LinkedHashMap<>();
	// What closes each running plugin, the last registered first: its part's undoing, then its context.
	private final Map<String, Deque<AutoCloseable>> running = new LinkedHashMap<>();
	private final @NotNull Path data;

	/**
	 * Makes the stage.
	 *
	 * @param part the part each plugin is attached to as it starts
	 * @param data the data folder of every plugin
	 */
	public PluginStage(@NotNull PluginPart part, @NotNull Path data) {
		this.data = data;
		yui.registerBean(PluginRegistrations.class, () -> (plugin, extension) -> {
			contexts.put(extension.descriptor().getId(), plugin);

			return part.attach(plugin, extension);
		});
		yui.registerBean(ConfigPath.class, () -> ConfigPath.of(data));
		yui.refresh();
	}

	/**
	 * Starts a plugin, which is attached to the part as its context starts.
	 *
	 * @param plugin the plugin to start
	 * @return its context
	 */
	public @NotNull ApplicationContext start(@NotNull Plugin plugin) {
		Deque<AutoCloseable> closing = new ArrayDeque<>();
		running.put(plugin.id(), closing);
		factory.create(plugin.main(), extension(plugin, closing));

		return contexts.get(plugin.id());
	}

	/**
	 * Stops a running plugin: detaches it from the part and closes its context.
	 *
	 * @param id the plugin's id
	 */
	public void stop(@NotNull String id) throws Exception {
		Deque<AutoCloseable> closing = running.remove(id);
		while (!closing.isEmpty()) closing.pop().close();
	}

	@Override
	public void close() throws Exception {
		List<String> ids = new ArrayList<>(running.keySet());
		for (String id : ids.reversed()) stop(id);
		yui.close();
	}

	private ExtensionContext extension(Plugin plugin, Deque<AutoCloseable> closing) {
		ExtensionDescriptor descriptor = mock(ExtensionDescriptor.class);
		when(descriptor.getId()).thenReturn(plugin.id());
		when(descriptor.getExports()).thenReturn(plugin.exports());
		when(descriptor.getDependencies()).thenReturn(plugin.dependencies().stream()
				.map(dependency -> ExtensionDescriptor.Dependency.builder().id(dependency).build())
				.toList());

		ExtensionContext extension = mock(ExtensionContext.class);
		when(extension.descriptor()).thenReturn(descriptor);
		when(extension.services()).thenReturn(mock(Services.class));
		when(extension.dataFolder()).thenReturn(data);
		doAnswer(invocation -> {
			closing.push(invocation.getArgument(0));

			return null;
		}).when(extension).onClose(any());

		return extension;
	}

	/**
	 * A plugin to start.
	 *
	 * @param id           its id
	 * @param main         its main class
	 * @param exports      the packages it exports
	 * @param dependencies the ids of the plugins it depends on
	 */
	public record Plugin(
			@NotNull String id,
			@NotNull Class<?> main,
			@NotNull List<String> exports,
			@NotNull List<String> dependencies
	) {
	}
}
