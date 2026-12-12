package me.whereareiam.yui.common.plugin;

import me.whereareiam.chassis.ExtensionContext;
import me.whereareiam.chassis.model.ExtensionDescriptor;
import me.whereareiam.yui.api.plugin.collection.PluginCollection;
import me.whereareiam.yui.common.plugin.part.PluginPart;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationContext;
import org.springframework.core.annotation.AnnotationAwareOrderComparator;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The {@link PluginCollection}s plugins offer, filled with the beans of the plugins depending on them. A starting
 * plugin's own beans of each collection's type go into the collections its running dependencies declare, and come out
 * again when it stops; it comes last, so its beans are offered once everything else of the plugin is registered.
 *
 * <p>Chassis hands a dependency's exported beans down into its dependent's context, the dependency's collections and
 * its beans of a collected type among them. A plugin's own beans are therefore those of its context that are no bean
 * of one of its dependencies.</p>
 */
@Component
@Order(12)
class CollectionsPart implements PluginPart {
	// The running plugins by id, with the collections each declares itself.
	private final Map<String, Running> running = new ConcurrentHashMap<>();

	@Override
	public @NotNull AutoCloseable attach(@NotNull ApplicationContext plugin, @NotNull ExtensionContext extension) {
		String id = extension.descriptor().getId();
		List<Running> dependencies = dependencies(extension.descriptor());
		Running own = new Running(plugin, declared(plugin, dependencies));
		running.put(id, own);

		for (Running dependency : dependencies)
			for (PluginCollection<?> collection : dependency.collections()) offer(collection, id, plugin, dependencies);

		return () -> {
			for (Running dependency : dependencies) dependency.collections().forEach(collection -> collection.unregister(id));
			running.remove(id, own);
		};
	}

	private List<Running> dependencies(ExtensionDescriptor descriptor) {
		return descriptor.getDependencies().stream()
				.map(dependency -> running.get(dependency.getId()))
				.filter(Objects::nonNull)
				.toList();
	}

	private static List<PluginCollection<?>> declared(ApplicationContext plugin, List<Running> dependencies) {
		List<PluginCollection<?>> declared = new ArrayList<>();
		for (PluginCollection<?> collection : ownBeans(plugin, PluginCollection.class, dependencies)) declared.add(collection);

		return List.copyOf(declared);
	}

	private static <T> void offer(PluginCollection<T> collection, String id, ApplicationContext plugin, List<Running> dependencies) {
		collection.register(id, ownBeans(plugin, collection.getType(), dependencies));
	}

	// The plugin's beans of the type, in its order, without those its dependencies handed it.
	private static <T> List<T> ownBeans(ApplicationContext plugin, Class<T> type, List<Running> dependencies) {
		Set<Object> received = Collections.newSetFromMap(new IdentityHashMap<>());
		for (Running dependency : dependencies) received.addAll(dependency.context().getBeansOfType(type).values());

		List<T> own = new ArrayList<>(plugin.getBeansOfType(type).values());
		own.removeIf(received::contains);
		AnnotationAwareOrderComparator.sort(own);

		return own;
	}

	/**
	 * A running plugin.
	 *
	 * @param context     its context
	 * @param collections the collections it declares itself
	 */
	private record Running(@NotNull ApplicationContext context, @NotNull List<PluginCollection<?>> collections) {
	}
}
