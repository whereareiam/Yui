package me.whereareiam.yui.common.service.interaction;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.model.ComponentAttributes;
import me.whereareiam.yui.api.model.PayloadButton;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.buttons.ButtonStyle;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.function.Function;

/**
 * Makes the buttons and menus of {@code DefaultInteractionService}: gives each its component id from its path and
 * binds what it carries, a payload or attributes, in {@link ComponentBindings}. A component that carries something
 * gets an id of its own, so two of one path carry their own values; a keyed button or menu carries its key in its id, and a
 * link button carries nothing.
 */
@Component
@RequiredArgsConstructor
public class ComponentCreation {
	private final @NotNull ComponentBindings bindings;

	/**
	 * Makes a component that carries nothing.
	 *
	 * @param path the component's path
	 * @param make makes the component from its id
	 * @param <C>  the type of component
	 * @return the component
	 */
	public <C> @NotNull C plain(@NotNull String path, @NotNull Function<String, C> make) {
		return make.apply(InteractionPaths.qualify(path));
	}

	/**
	 * Makes a component whose id carries a key of its own, which needs nothing kept.
	 *
	 * @param path the component's path
	 * @param key  the key, without the separators of an id
	 * @param make makes the component from its id
	 * @param <C>  the type of component
	 * @return the component
	 * @throws IllegalArgumentException if the key holds a separator
	 */
	public <C> @NotNull C keyed(@NotNull String path, @NotNull String key, @NotNull Function<String, C> make) {
		return make.apply(InteractionPaths.keyed(path, key));
	}

	/**
	 * Makes a button whose id carries a key of its own, which needs nothing kept.
	 *
	 * @param style the button's style, never a link
	 * @param path  the button's path
	 * @param key   the key, without the separators of an id
	 * @param make  makes the button from its id
	 * @return the button
	 * @throws IllegalArgumentException if the style is a link or the key holds a separator
	 */
	public @NotNull Button keyedButton(
			@NotNull ButtonStyle style,
			@NotNull String path,
			@NotNull String key,
			@NotNull Function<String, Button> make
	) {
		if (style == ButtonStyle.LINK) throw new IllegalArgumentException("Link buttons cannot carry a key");

		return keyed(path, key, make);
	}

	/**
	 * Makes a component that carries attributes.
	 *
	 * @param path       the component's path
	 * @param attributes the attributes it carries
	 * @param make       makes the component from its id
	 * @param <C>        the type of component
	 * @return the component
	 */
	public <C> @NotNull C attributed(@NotNull String path, @NotNull ComponentAttributes attributes, @NotNull Function<String, C> make) {
		String componentId = InteractionPaths.unique(path);
		C component = make.apply(componentId);
		bindings.bind(componentId, attributes);

		return component;
	}

	/**
	 * Makes a button that carries attributes.
	 *
	 * @param style      the button's style, never a link
	 * @param path       the button's path
	 * @param attributes the attributes it carries
	 * @param make       makes the button from its id
	 * @return the button
	 * @throws IllegalArgumentException if the style is a link
	 */
	public @NotNull Button attributedButton(
			@NotNull ButtonStyle style,
			@NotNull String path,
			@NotNull ComponentAttributes attributes,
			@NotNull Function<String, Button> make
	) {
		if (style == ButtonStyle.LINK) throw new IllegalArgumentException("Link buttons cannot carry attributes");

		return attributed(path, attributes, make);
	}

	/**
	 * Makes a button that carries a payload.
	 *
	 * @param style   the button's style, never a link
	 * @param path    the button's path
	 * @param payload the payload it carries
	 * @param make    makes the button from its id
	 * @return the button with its payload
	 * @throws IllegalArgumentException if the style is a link
	 */
	public @NotNull PayloadButton payloadButton(
			@NotNull ButtonStyle style,
			@NotNull String path,
			@NotNull String payload,
			@NotNull Function<String, Button> make
	) {
		return payloadButton(style, path, payload, ComponentAttributes.empty(), make);
	}

	/**
	 * Makes a button that carries a payload and attributes.
	 *
	 * @param style      the button's style, never a link
	 * @param path       the button's path
	 * @param payload    the payload it carries
	 * @param attributes the attributes it carries; empty ones bind nothing
	 * @param make       makes the button from its id
	 * @return the button with its payload
	 * @throws IllegalArgumentException if the style is a link
	 */
	public @NotNull PayloadButton payloadButton(
			@NotNull ButtonStyle style,
			@NotNull String path,
			@NotNull String payload,
			@NotNull ComponentAttributes attributes,
			@NotNull Function<String, Button> make
	) {
		if (style == ButtonStyle.LINK) throw new IllegalArgumentException("Link buttons cannot carry a payload");

		String componentId = InteractionPaths.unique(path);
		Button button = make.apply(componentId);
		bindings.putPayload(componentId, payload);
		bindings.bind(componentId, attributes);

		return new PayloadButton(button, payload);
	}
}
