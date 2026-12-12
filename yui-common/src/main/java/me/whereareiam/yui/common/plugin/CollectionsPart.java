package me.whereareiam.yui.common.plugin;

import me.whereareiam.chassis.ExtensionContext;
import me.whereareiam.chassis.model.ExtensionDescriptor;
import me.whereareiam.yui.api.plugin.collection.PluginCollection;
import me.whereareiam.yui.common.plugin.part.PluginPart;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationContext;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The {@link PluginCollection}s plugins offer, filled with the beans of the plugins depending on them. A starting
 * plugin's own beans of each collection's type ({@link OwnBeans}) go into the collections its running dependencies
 * declare, and come out again when it stops. It comes last, so its beans are offered once everything else of the
 * plugin is registered.
 */
@Component
@Order(12)
class CollectionsPart implements PluginPart {
	// The collections each running plugin declares itself, by its id.
	private final Map<String, List<PluginCollection<?>>> declared = new ConcurrentHashMap<>();

	@Override
	public @NotNull AutoCloseable attach(@NotNull ApplicationContext plugin, @NotNull ExtensionContext extension) {
		String id = extension.descriptor().getId();
		List<PluginCollection<?>> own = new ArrayList<>();
		for (PluginCollection<?> collection : OwnBeans.of(plugin, PluginCollection.class)) own.add(collection);
		declared.put(id, List.copyOf(own));

		List<PluginCollection<?>> offered = offeredTo(extension.descriptor());
		for (PluginCollection<?> collection : offered) offer(collection, id, plugin);

		return () -> {
			offered.forEach(collection -> collection.unregister(id));
			declared.remove(id);
		};
	}

	// The collections the plugin's running dependencies declare.
	private List<PluginCollection<?>> offeredTo(ExtensionDescriptor descriptor) {
		return descriptor.getDependencies().stream()
				.flatMap(dependency -> declared.getOrDefault(dependency.getId(), List.of()).stream())
				.toList();
	}

	private static <T> void offer(PluginCollection<T> collection, String id, ApplicationContext plugin) {
		collection.register(id, OwnBeans.of(plugin, collection.getType()));
	}
}
