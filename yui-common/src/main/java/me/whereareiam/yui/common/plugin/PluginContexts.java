package me.whereareiam.yui.common.plugin;

import me.whereareiam.chassis.ExtensionContext;
import me.whereareiam.chassis.model.ExtensionDescriptor;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The contexts of the running plugins, by id, and which beans of a plugin's context are its own.
 *
 * <p>Chassis hands a dependency's exported beans down into its dependent's context, as the same objects. A plugin part
 * that took every bean of a type from a dependent's context would register the dependency's beans a second time, and
 * take them away from the dependency when the dependent stops. So every part asks here for the plugin's own beans:
 * those of its context that are no bean of one of its running dependencies.</p>
 */
@Component
public class PluginContexts {
	private final Map<String, ApplicationContext> running = new ConcurrentHashMap<>();

	/**
	 * Keeps an attaching plugin's context, before its parts attach.
	 *
	 * @param id     the plugin's id
	 * @param plugin its context
	 * @return lets the context go, once its parts are detached
	 */
	public @NotNull AutoCloseable add(@NotNull String id, @NotNull ApplicationContext plugin) {
		running.put(id, plugin);

		return () -> running.remove(id, plugin);
	}

	/**
	 * Gives a plugin's own beans of a type, without those its dependencies handed it.
	 *
	 * @param plugin    the plugin's context
	 * @param extension the plugin's context of this load, which names its dependencies
	 * @param type      the type of bean
	 * @return the beans, in the order of the plugin's context
	 */
	public <T> @NotNull List<T> ownBeans(@NotNull ApplicationContext plugin, @NotNull ExtensionContext extension, @NotNull Class<T> type) {
		Set<Object> received = Collections.newSetFromMap(new IdentityHashMap<>());
		for (ExtensionDescriptor.Dependency dependency : extension.descriptor().getDependencies()) {
			ApplicationContext source = running.get(dependency.getId());
			if (source != null) received.addAll(source.getBeansOfType(type).values());
		}

		List<T> own = new ArrayList<>(plugin.getBeansOfType(type).values());
		own.removeIf(received::contains);

		return List.copyOf(own);
	}
}
