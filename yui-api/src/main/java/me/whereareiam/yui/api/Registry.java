package me.whereareiam.yui.api;

import org.jetbrains.annotations.NotNull;

import java.util.Collection;

/**
 * A registry of one kind of element, such as the {@link Reloadable}s of {@code /yui reload}.
 *
 * <p>Yui fills its registries by itself with the beans of the element's type, of its own context and of each running
 * plugin's; a bean never registers itself. {@link #register} and {@link #unregister} are for elements that are no
 * bean, which Yui adds while a plugin runs.</p>
 *
 * @param <T> the type of element that can be registered in this registry
 */
public interface Registry<T> {
	/**
	 * Registers a new element in this registry.
	 *
	 * @param object the element to register
	 */
	void register(@NotNull T object);

	/**
	 * Removes an element, such as one a stopping plugin registered. An element that is not registered changes nothing.
	 *
	 * @param object the element to remove
	 */
	void unregister(@NotNull T object);

	/**
	 * Gets all registered elements from this registry.
	 *
	 * @return a collection of all registered elements
	 */
	@NotNull Collection<T> getAll();
}
