package me.whereareiam.yui.common.service.interaction;

import lombok.extern.slf4j.Slf4j;
import net.dv8tion.jda.api.events.interaction.component.GenericComponentInteractionCreateEvent;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * The handlers of component interactions, one per path: {@code DefaultInteractionService} registers them and hands
 * every component interaction JDA receives to the handler of its path, when the event is of the handler's type.
 */
@Slf4j
@Component
public class InteractionHandlers {
	private final Map<String, Registered<?>> handlers = new ConcurrentHashMap<>();

	/**
	 * Registers the handler of a path, in place of an earlier one.
	 *
	 * @param path    the path, Yui's own when it names no owner
	 * @param type    the events the handler takes
	 * @param handler the handler
	 * @param <E>     the type of event
	 */
	public <E extends GenericComponentInteractionCreateEvent> void register(
			@NotNull String path,
			@NotNull Class<E> type,
			@NotNull Consumer<E> handler
	) {
		String key = InteractionPaths.qualify(path);
		Registered<?> previous = handlers.put(key, new Registered<>(type, handler));
		if (previous != null) {
			log.warn("Overwriting existing interaction handler for path: {} (previous type: {}, new type: {})",
					key, previous.type().getSimpleName(), type.getSimpleName());
		}

		log.debug("Registered interaction handler for path: {} with type: {}", key, type.getSimpleName());
	}

	/**
	 * Hands an interaction to the handler of its component's path, if there is one for its type of event.
	 *
	 * @param event the interaction
	 */
	public void dispatch(@NotNull GenericComponentInteractionCreateEvent event) {
		String path = InteractionPaths.pathOf(event.getComponentId());
		Registered<?> registered = handlers.get(path);
		if (registered != null && registered.accepts(event)) {
			registered.handle(event);
			return;
		}

		log.debug("No interaction handler found for path: {} (event: {})", path, event.getClass().getSimpleName());
	}

	/**
	 * Removes the handlers whose paths start with the prefix, those of one plugin.
	 *
	 * @param prefix the start of the paths
	 * @return how many handlers were removed
	 */
	public long remove(@NotNull String prefix) {
		long before = handlers.size();
		handlers.keySet().removeIf(key -> key.startsWith(prefix));

		return before - handlers.size();
	}

	private record Registered<E extends GenericComponentInteractionCreateEvent>(Class<E> type, Consumer<E> consumer) {
		boolean accepts(GenericComponentInteractionCreateEvent event) {
			return type.isInstance(event);
		}

		void handle(GenericComponentInteractionCreateEvent event) {
			consumer.accept(type.cast(event));
		}
	}
}
