package me.whereareiam.yui.api.service;

import me.whereareiam.yui.api.model.ComponentAttributes;
import me.whereareiam.yui.api.model.Key;
import me.whereareiam.yui.api.model.PayloadButton;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.buttons.ButtonStyle;
import net.dv8tion.jda.api.components.selections.EntitySelectMenu;
import net.dv8tion.jda.api.components.selections.StringSelectMenu;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.events.interaction.component.GenericComponentInteractionCreateEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Yui's interactions where nobody clicks: a component's id is its path, what is bound to it is kept, and the paths of
 * handlers are remembered, but no event ever reaches one. Stands in for Yui's own service, which needs Discord, where
 * a plugin's context only has to find one beneath it, or code under test only has to make buttons.
 */
public final class IdleInteractionService implements InteractionService {
	private final Map<String, String> payloads = new HashMap<>();
	private final Map<String, ComponentAttributes> attributes = new HashMap<>();
	private final Set<String> handlers = new HashSet<>();

	@Override
	public @NotNull Button createButton(@NotNull ButtonStyle style, @NotNull String path, @NotNull String label) {
		return Button.of(style, path, label);
	}

	@Override
	public @NotNull Button createButton(@NotNull ButtonStyle style, @NotNull String path, @NotNull Emoji emoji) {
		return Button.of(style, path, emoji);
	}

	@Override
	public @NotNull Button createKeyedButton(
			@NotNull ButtonStyle style,
			@NotNull String path,
			@NotNull String key,
			@NotNull String label
	) {
		return Button.of(style, path + "#" + key, label);
	}

	@Override
	public @NotNull PayloadButton createButton(
			@NotNull ButtonStyle style,
			@NotNull String path,
			@NotNull String label,
			@NotNull String payload
	) {
		payloads.put(path, payload);

		return new PayloadButton(Button.of(style, path, label), payload);
	}

	@Override
	public @NotNull PayloadButton createButton(
			@NotNull ButtonStyle style,
			@NotNull String path,
			@NotNull Emoji emoji,
			@NotNull String payload
	) {
		payloads.put(path, payload);

		return new PayloadButton(Button.of(style, path, emoji), payload);
	}

	@Override
	public @NotNull Button createButton(
			@NotNull ButtonStyle style,
			@NotNull String path,
			@NotNull String label,
			@NotNull ComponentAttributes attributes
	) {
		bindAttributes(path, attributes);

		return Button.of(style, path, label);
	}

	@Override
	public @NotNull Button createButton(
			@NotNull ButtonStyle style,
			@NotNull String path,
			@NotNull Emoji emoji,
			@NotNull ComponentAttributes attributes
	) {
		bindAttributes(path, attributes);

		return Button.of(style, path, emoji);
	}

	@Override
	public @NotNull PayloadButton createButton(
			@NotNull ButtonStyle style,
			@NotNull String path,
			@NotNull String label,
			@NotNull String payload,
			@NotNull ComponentAttributes attributes
	) {
		bindAttributes(path, attributes);

		return createButton(style, path, label, payload);
	}

	@Override
	public @NotNull PayloadButton createButton(
			@NotNull ButtonStyle style,
			@NotNull String path,
			@NotNull Emoji emoji,
			@NotNull String payload,
			@NotNull ComponentAttributes attributes
	) {
		bindAttributes(path, attributes);

		return createButton(style, path, emoji, payload);
	}

	@Override
	public @NotNull StringSelectMenu.Builder createStringSelectMenu(@NotNull String path) {
		return StringSelectMenu.create(path);
	}

	@Override
	public @NotNull StringSelectMenu.Builder createKeyedStringSelectMenu(@NotNull String path, @NotNull String key) {
		return StringSelectMenu.create(path + "#" + key);
	}

	@Override
	public @NotNull EntitySelectMenu.Builder createKeyedEntitySelectMenu(
			@NotNull String path,
			@NotNull String key,
			@NotNull Collection<EntitySelectMenu.SelectTarget> targets
	) {
		return EntitySelectMenu.create(path + "#" + key, targets);
	}

	@Override
	public @NotNull StringSelectMenu.Builder createStringSelectMenu(@NotNull String path, @NotNull ComponentAttributes attributes) {
		bindAttributes(path, attributes);

		return StringSelectMenu.create(path);
	}

	@Override
	public @NotNull EntitySelectMenu.Builder createEntitySelectMenu(@NotNull String path, @NotNull EntitySelectMenu.SelectTarget t) {
		return EntitySelectMenu.create(path, t);
	}

	@Override
	public @NotNull EntitySelectMenu.Builder createEntitySelectMenu(
			@NotNull String path,
			@NotNull EntitySelectMenu.SelectTarget t,
			@NotNull ComponentAttributes attributes
	) {
		bindAttributes(path, attributes);

		return EntitySelectMenu.create(path, t);
	}

	@Override
	public @Nullable String getPayload(@NotNull GenericComponentInteractionCreateEvent event) {
		return payloads.get(event.getComponentId());
	}

	@Override
	public @Nullable String getKey(@NotNull GenericComponentInteractionCreateEvent event) {
		String id = event.getComponentId();

		return id.indexOf('#') < 0 ? null : id.substring(id.indexOf('#') + 1);
	}

	@Override
	public @NotNull ComponentAttributes getAttributes(@NotNull GenericComponentInteractionCreateEvent event) {
		return attributes.getOrDefault(event.getComponentId(), ComponentAttributes.empty());
	}

	@Override
	public void bindAttributes(@NotNull String componentId, @NotNull ComponentAttributes attributes) {
		this.attributes.put(componentId, attributes);
	}

	@Override
	public void unbindAttributes(@NotNull String componentId) {
		attributes.remove(componentId);
	}

	@Override
	public <T> void unbindAllByAttribute(@NotNull Key<T> key, @NotNull T value) {
		attributes.values().removeIf(bound -> bound.get(key).filter(value::equals).isPresent());
	}

	@Override
	public <E extends GenericComponentInteractionCreateEvent> void registerHandler(
			@NotNull String path,
			@NotNull Class<E> type,
			@NotNull Consumer<E> handler
	) {
		handlers.add(path);
	}

	@Override
	public void unregister(@Nullable String pluginId) {
		if (pluginId == null || pluginId.isBlank()) return;

		handlers.removeIf(path -> path.startsWith(pluginId + ":"));
		payloads.keySet().removeIf(path -> path.startsWith(pluginId + ":"));
	}
}
