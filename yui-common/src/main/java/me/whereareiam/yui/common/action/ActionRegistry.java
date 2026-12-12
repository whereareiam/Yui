package me.whereareiam.yui.common.action;

import lombok.Value;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.action.ActionContext;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.lang.reflect.InvocationTargetException;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The actions offered now, by their full names: Yui's own and those of the plugins that run.
 */
@Slf4j
@Component
public class ActionRegistry {
	private final Map<String, Offered<?>> actions = new ConcurrentHashMap<>();

	/**
	 * @param action an action
	 * @throws IllegalStateException when its name is taken
	 */
	void register(@NotNull Offered<?> action) {
		Offered<?> taken = actions.putIfAbsent(action.qualified(), action);
		if (taken != null)
			throw new IllegalStateException("The action " + action.qualified() + " is offered already by " + taken.getSource());

		log.debug("[Actions] Offering {}", action.qualified());
	}

	/**
	 * Removes the actions of a stopping plugin.
	 *
	 * @param owner the plugin's id
	 */
	void unregister(@NotNull String owner) {
		actions.values().removeIf(action -> Objects.equals(owner, action.getOwner()));
	}

	/**
	 * @param qualified an action's full name
	 * @return the action, while it is offered
	 */
	@NotNull Optional<Offered<?>> find(@NotNull String qualified) {
		return Optional.ofNullable(actions.get(qualified));
	}

	/**
	 * @param qualified an action's full name
	 * @return the text of its label, {@code <owner>.actions.<name>.label}, which is known before the action is
	 */
	static @NotNull Message label(@NotNull String qualified) {
		int colon = qualified.indexOf(':');
		String prefix = colon < 0 ? "" : qualified.substring(0, colon) + ".";

		return Message.of(prefix + "actions." + qualified.substring(colon + 1) + ".label");
	}

	/**
	 * An action Yui or a plugin offers: how it is called and the type its input is read into.
	 *
	 * @param <I> the type of its input, {@link Void} when it takes none
	 */
	@Value
	static class Offered<I> {
		/**
		 * The plugin's id, {@code null} for Yui's own.
		 */
		@Nullable String owner;

		@NotNull String name;

		@NotNull Class<I> input;

		@NotNull Call<I> call;

		/**
		 * What offers it, such as its method, to name it in a problem.
		 */
		@NotNull String source;

		/**
		 * @return its full name, {@code tickets:open}, or the name alone for Yui's own
		 */
		@NotNull String qualified() {
			return owner == null ? name : owner + ":" + name;
		}

		/**
		 * @return whether it takes an input
		 */
		boolean takesInput() {
			return input != Void.class;
		}
	}

	/**
	 * Calls an action's method, which may fail as the method or as an inaccessible one.
	 *
	 * @param <I> the type of its input
	 */
	@FunctionalInterface
	interface Call<I> {
		void call(@NotNull ActionContext context, @Nullable I input) throws IllegalAccessException, InvocationTargetException;
	}
}
