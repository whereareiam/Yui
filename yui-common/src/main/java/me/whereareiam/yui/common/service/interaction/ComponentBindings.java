package me.whereareiam.yui.common.service.interaction;

import me.whereareiam.yui.api.model.ComponentAttributes;
import me.whereareiam.yui.api.model.Key;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * What components carry to their handlers, by component id: the payload of a payload button and the attributes of
 * a button or menu. {@link ComponentCreation} binds them when it makes a component, and the handler reads them back
 * through {@code DefaultInteractionService}.
 */
@Component
public class ComponentBindings {
	private final Map<String, String> payloads = new ConcurrentHashMap<>();
	private final Map<String, ComponentAttributes> attributes = new ConcurrentHashMap<>();

	void putPayload(@NotNull String componentId, @NotNull String payload) {
		payloads.put(componentId, payload);
	}

	/**
	 * Gives the payload of a component.
	 *
	 * @param componentId the component's id
	 * @return the payload, or {@code null} when the component carries none
	 */
	public @Nullable String payload(@NotNull String componentId) {
		return payloads.get(componentId);
	}

	/**
	 * Gives the attributes of a component.
	 *
	 * @param componentId the component's id
	 * @return the attributes, empty when the component carries none
	 */
	public @NotNull ComponentAttributes attributes(@NotNull String componentId) {
		ComponentAttributes bound = attributes.get(componentId);

		return bound == null ? ComponentAttributes.empty() : bound;
	}

	/**
	 * Binds attributes to a component; empty attributes remove those bound.
	 *
	 * @param componentId the component's id
	 * @param bound       the attributes
	 */
	public void bind(@NotNull String componentId, @NotNull ComponentAttributes bound) {
		if (bound.isEmpty()) {
			attributes.remove(componentId);
			return;
		}

		attributes.put(componentId, bound);
	}

	/**
	 * Removes the attributes of a component.
	 *
	 * @param componentId the component's id
	 */
	public void unbind(@NotNull String componentId) {
		attributes.remove(componentId);
	}

	/**
	 * Removes the attributes of every component whose attributes hold the value under the key.
	 *
	 * @param key   the attribute's key
	 * @param value the attribute's value
	 * @param <T>   the type of the value
	 */
	public <T> void unbindAllByAttribute(@NotNull Key<T> key, @NotNull T value) {
		attributes.entrySet().removeIf(entry -> entry.getValue().get(key).filter(value::equals).isPresent());
	}

	/**
	 * Removes the payloads of the components whose ids start with the prefix, those of one plugin.
	 *
	 * @param prefix the start of the ids
	 * @return how many payloads were removed
	 */
	public long removePayloads(@NotNull String prefix) {
		long before = payloads.size();
		payloads.keySet().removeIf(id -> id.startsWith(prefix));

		return before - payloads.size();
	}

	/**
	 * Removes the attributes of the components whose ids start with the prefix, those of one plugin.
	 *
	 * @param prefix the start of the ids
	 * @return how many attribute bindings were removed
	 */
	public long removeAttributes(@NotNull String prefix) {
		long before = attributes.size();
		attributes.keySet().removeIf(id -> id.startsWith(prefix));

		return before - attributes.size();
	}
}
