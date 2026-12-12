package me.whereareiam.yui.api.plugin;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.model.ComponentAttributes;
import me.whereareiam.yui.api.model.Key;
import me.whereareiam.yui.api.model.PayloadButton;
import me.whereareiam.yui.api.service.InteractionService;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.buttons.ButtonStyle;
import net.dv8tion.jda.api.components.selections.EntitySelectMenu;
import net.dv8tion.jda.api.components.selections.StringSelectMenu;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.events.interaction.component.GenericComponentInteractionCreateEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.function.Consumer;

/**
 * A plugin's {@link InteractionService}: every listener path it names is qualified with the plugin's id
 * ({@code onboarding:start}), so plugins cannot take each other's paths.
 */
@RequiredArgsConstructor
public class PluginInteractionService implements InteractionService {
	private final @NotNull String pluginId;
	private final @NotNull InteractionService delegate;

	/**
	 * Qualifies a listener path with a plugin's id, unless it names an owner already.
	 *
	 * @param pluginId the plugin's id
	 * @param path     the path as the plugin names it
	 * @return the path under the plugin's id, such as {@code onboarding:start}
	 */
	public static @NotNull String qualify(@NotNull String pluginId, @Nullable String path) {
		if (path == null) return pluginId + ":";

		return path.indexOf(':') >= 0 ? path : pluginId + ":" + path;
	}

	private @NotNull String qualify(@Nullable String path) {
		return qualify(pluginId, path);
	}

	@Override
	public @NotNull Button createButton(@NotNull ButtonStyle style, @NotNull String path, @NotNull String label) {
		return delegate.createButton(style, qualify(path), label);
	}

	@Override
	public @NotNull Button createButton(@NotNull ButtonStyle style, @NotNull String path, @NotNull Emoji emoji) {
		return delegate.createButton(style, qualify(path), emoji);
	}

	@Override
	public @NotNull Button createKeyedButton(
			@NotNull ButtonStyle style,
			@NotNull String path,
			@NotNull String key,
			@NotNull String label
	) {
		return delegate.createKeyedButton(style, qualify(path), key, label);
	}

	@Override
	public @NotNull PayloadButton createButton(
			@NotNull ButtonStyle style,
			@NotNull String path,
			@NotNull String label,
			@NotNull String payload
	) {
		return delegate.createButton(style, qualify(path), label, payload);
	}

	@Override
	public @NotNull PayloadButton createButton(
			@NotNull ButtonStyle style,
			@NotNull String path,
			@NotNull Emoji emoji,
			@NotNull String payload
	) {
		return delegate.createButton(style, qualify(path), emoji, payload);
	}

	@Override
	public @NotNull Button createButton(
			@NotNull ButtonStyle style,
			@NotNull String path,
			@NotNull String label,
			@NotNull ComponentAttributes attributes
	) {
		return delegate.createButton(style, qualify(path), label, attributes);
	}

	@Override
	public @NotNull Button createButton(
			@NotNull ButtonStyle style,
			@NotNull String path,
			@NotNull Emoji emoji,
			@NotNull ComponentAttributes attributes
	) {
		return delegate.createButton(style, qualify(path), emoji, attributes);
	}

	@Override
	public @NotNull PayloadButton createButton(
			@NotNull ButtonStyle style,
			@NotNull String path,
			@NotNull String label,
			@NotNull String payload,
			@NotNull ComponentAttributes attributes
	) {
		return delegate.createButton(style, qualify(path), label, payload, attributes);
	}

	@Override
	public @NotNull PayloadButton createButton(
			@NotNull ButtonStyle style,
			@NotNull String path,
			@NotNull Emoji emoji,
			@NotNull String payload,
			@NotNull ComponentAttributes attributes
	) {
		return delegate.createButton(style, qualify(path), emoji, payload, attributes);
	}

	@Override
	public @NotNull StringSelectMenu.Builder createStringSelectMenu(@NotNull String path) {
		return delegate.createStringSelectMenu(qualify(path));
	}

	@Override
	public @NotNull StringSelectMenu.Builder createKeyedStringSelectMenu(@NotNull String path, @NotNull String key) {
		return delegate.createKeyedStringSelectMenu(qualify(path), key);
	}

	@Override
	public @NotNull EntitySelectMenu.Builder createKeyedEntitySelectMenu(
			@NotNull String path,
			@NotNull String key,
			@NotNull Collection<EntitySelectMenu.SelectTarget> targets
	) {
		return delegate.createKeyedEntitySelectMenu(qualify(path), key, targets);
	}

	@Override
	public @NotNull StringSelectMenu.Builder createStringSelectMenu(
			@NotNull String path,
			@NotNull ComponentAttributes attributes
	) {
		return delegate.createStringSelectMenu(qualify(path), attributes);
	}

	@Override
	public @NotNull EntitySelectMenu.Builder createEntitySelectMenu(
			@NotNull String path,
			@NotNull EntitySelectMenu.SelectTarget t
	) {
		return delegate.createEntitySelectMenu(qualify(path), t);
	}

	@Override
	public @NotNull EntitySelectMenu.Builder createEntitySelectMenu(
			@NotNull String path,
			@NotNull EntitySelectMenu.SelectTarget t,
			@NotNull ComponentAttributes attributes
	) {
		return delegate.createEntitySelectMenu(qualify(path), t, attributes);
	}

	@Override
	public @Nullable String getPayload(@NotNull GenericComponentInteractionCreateEvent event) {
		return delegate.getPayload(event);
	}

	@Override
	public @Nullable String getKey(@NotNull GenericComponentInteractionCreateEvent event) {
		return delegate.getKey(event);
	}

	@Override
	public @NotNull ComponentAttributes getAttributes(@NotNull GenericComponentInteractionCreateEvent event) {
		return delegate.getAttributes(event);
	}

	@Override
	public void bindAttributes(@NotNull String componentId, @NotNull ComponentAttributes attributes) {
		delegate.bindAttributes(componentId, attributes);
	}

	@Override
	public void unbindAttributes(@NotNull String componentId) {
		delegate.unbindAttributes(componentId);
	}

	@Override
	public <T> void unbindAllByAttribute(@NotNull Key<T> key, @NotNull T value) {
		delegate.unbindAllByAttribute(key, value);
	}

	@Override
	public <E extends GenericComponentInteractionCreateEvent> void registerHandler(
			@NotNull String path,
			@NotNull Class<E> type,
			@NotNull Consumer<E> handler
	) {
		delegate.registerHandler(qualify(path), type, handler);
	}

	@Override
	public void unregister(@Nullable String pluginId) {
		delegate.unregister(pluginId);
	}
}
