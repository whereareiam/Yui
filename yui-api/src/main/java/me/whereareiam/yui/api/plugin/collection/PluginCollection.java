package me.whereareiam.yui.api.plugin.collection;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * An extension point a plugin offers the plugins that depend on it: every bean of {@link #getType()} in their contexts.
 * The offering plugin declares the collection as a bean of its own context; Yui fills it with a dependent's beans of the
 * type when the dependent starts and takes them out again when it stops, so neither side registers anything.
 *
 * <pre>{@code
 * // Assistant, which exports me.whereareiam.yui.assistant.api with AssistantTool in it
 * @Bean
 * public PluginCollection<AssistantTool> assistantTools() {
 *     return new PluginCollection<>(AssistantTool.class);
 * }
 *
 * // Tickets, which names assistant among its dependencies
 * @Component
 * public class OpenTicketTool implements AssistantTool {
 * }
 * }</pre>
 *
 * <p>Only a plugin's own beans are collected, not those its dependencies hand it, and only from the plugins that name
 * the offering plugin as a dependency. The offering plugin's own beans of the type are not among them.</p>
 *
 * @param <T> the type of bean collected, which the offering plugin exports
 */
@RequiredArgsConstructor
public final class PluginCollection<T> {
	/**
	 * The type of bean collected.
	 */
	@Getter
	private final @NotNull Class<T> type;
	private final List<CollectedBean<T>> collected = new CopyOnWriteArrayList<>();

	/**
	 * Gives what the running dependents offer: the plugins in the order they started, each plugin's beans in the order of
	 * its context ({@code @Order}). Plugins start and stop while the result is read, so it is a copy.
	 *
	 * @return the collected beans with the plugin each came from
	 */
	public @NotNull List<CollectedBean<T>> all() {
		return List.copyOf(collected);
	}

	/**
	 * Adds a starting dependent's beans. Yui calls it as the dependent starts; a plugin never does.
	 *
	 * @param plugin the dependent's id
	 * @param beans  its own beans of the type, in its order
	 * @throws IllegalStateException when the plugin's beans are in the collection already
	 */
	public synchronized void register(@NotNull String plugin, @NotNull List<? extends T> beans) {
		if (collected.stream().anyMatch(bean -> bean.getPlugin().equals(plugin)))
			throw new IllegalStateException("The beans of '" + plugin + "' are collected already");

		collected.addAll(beans.stream().map(bean -> new CollectedBean<T>(plugin, bean)).toList());
	}

	/**
	 * Takes out a stopping dependent's beans. Yui calls it as the dependent stops; a plugin never does. A plugin whose
	 * beans are not collected changes nothing.
	 *
	 * @param plugin the dependent's id
	 */
	public synchronized void unregister(@NotNull String plugin) {
		collected.removeIf(bean -> bean.getPlugin().equals(plugin));
	}
}
