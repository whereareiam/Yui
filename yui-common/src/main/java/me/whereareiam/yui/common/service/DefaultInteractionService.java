package me.whereareiam.yui.common.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.model.ComponentAttributes;
import me.whereareiam.yui.api.model.Key;
import me.whereareiam.yui.api.model.PayloadButton;
import me.whereareiam.yui.api.service.InteractionService;
import me.whereareiam.yui.common.server.ServerEvents;
import me.whereareiam.yui.common.service.interaction.ComponentBindings;
import me.whereareiam.yui.common.service.interaction.ComponentCreation;
import me.whereareiam.yui.common.service.interaction.InteractionHandlers;
import me.whereareiam.yui.common.service.interaction.InteractionPaths;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.buttons.ButtonStyle;
import net.dv8tion.jda.api.components.selections.EntitySelectMenu;
import net.dv8tion.jda.api.components.selections.StringSelectMenu;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.events.interaction.component.GenericComponentInteractionCreateEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.function.Consumer;

/**
 * Yui's {@link InteractionService}, the one door to its buttons, menus and their handlers. Each operation is its use
 * case's: {@link ComponentCreation} makes the components, {@link ComponentBindings} keeps what they carry and
 * {@link InteractionHandlers} holds the handlers, to which this service hands every component interaction of
 * its server. Paths without an owner are Yui's own; a plugin's arrive qualified with its id through the plugin's own
 * service.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DefaultInteractionService implements InteractionService, InitializingBean {
	private final @NotNull ServerEvents events;
	private final @NotNull InteractionHandlers handlers;
	private final @NotNull ComponentBindings bindings;
	private final @NotNull ComponentCreation creation;

	@Override
	public void afterPropertiesSet() {
		events.attach(new ListenerAdapter() {
			@Override
			public void onGenericComponentInteractionCreate(@NotNull GenericComponentInteractionCreateEvent event) {
				handlers.dispatch(event);
			}
		});
		log.info("InteractionService initialized and its listener attached");
	}

	@Override
	public @NotNull Button createButton(@NotNull ButtonStyle style, @NotNull String path, @NotNull String label) {
		return creation.plain(path, id -> Button.of(style, id, label));
	}

	@Override
	public @NotNull Button createButton(@NotNull ButtonStyle style, @NotNull String path, @NotNull Emoji emoji) {
		return creation.plain(path, id -> Button.of(style, id, emoji));
	}

	@Override
	public @NotNull Button createKeyedButton(
			@NotNull ButtonStyle style,
			@NotNull String path,
			@NotNull String key,
			@NotNull String label
	) {
		return creation.keyedButton(style, path, key, id -> Button.of(style, id, label));
	}

	@Override
	public @NotNull PayloadButton createButton(
			@NotNull ButtonStyle style,
			@NotNull String path,
			@NotNull String label,
			@NotNull String payload
	) {
		return creation.payloadButton(style, path, payload, id -> Button.of(style, id, label));
	}

	@Override
	public @NotNull PayloadButton createButton(
			@NotNull ButtonStyle style,
			@NotNull String path,
			@NotNull Emoji emoji,
			@NotNull String payload
	) {
		return creation.payloadButton(style, path, payload, id -> Button.of(style, id, emoji));
	}

	@Override
	public @NotNull Button createButton(
			@NotNull ButtonStyle style,
			@NotNull String path,
			@NotNull String label,
			@NotNull ComponentAttributes attributes
	) {
		return creation.attributedButton(style, path, attributes, id -> Button.of(style, id, label));
	}

	@Override
	public @NotNull Button createButton(
			@NotNull ButtonStyle style,
			@NotNull String path,
			@NotNull Emoji emoji,
			@NotNull ComponentAttributes attributes
	) {
		return creation.attributedButton(style, path, attributes, id -> Button.of(style, id, emoji));
	}

	@Override
	public @NotNull PayloadButton createButton(
			@NotNull ButtonStyle style,
			@NotNull String path,
			@NotNull String label,
			@NotNull String payload,
			@NotNull ComponentAttributes attributes
	) {
		return creation.payloadButton(style, path, payload, attributes, id -> Button.of(style, id, label));
	}

	@Override
	public @NotNull PayloadButton createButton(
			@NotNull ButtonStyle style,
			@NotNull String path,
			@NotNull Emoji emoji,
			@NotNull String payload,
			@NotNull ComponentAttributes attributes
	) {
		return creation.payloadButton(style, path, payload, attributes, id -> Button.of(style, id, emoji));
	}

	@Override
	public @NotNull StringSelectMenu.Builder createStringSelectMenu(@NotNull String path) {
		return creation.plain(path, StringSelectMenu::create);
	}

	@Override
	public @NotNull StringSelectMenu.Builder createKeyedStringSelectMenu(@NotNull String path, @NotNull String key) {
		return creation.keyed(path, key, StringSelectMenu::create);
	}

	@Override
	public @NotNull EntitySelectMenu.Builder createKeyedEntitySelectMenu(
			@NotNull String path,
			@NotNull String key,
			@NotNull Collection<EntitySelectMenu.SelectTarget> targets
	) {
		return creation.keyed(path, key, id -> EntitySelectMenu.create(id, targets));
	}

	@Override
	public @NotNull StringSelectMenu.Builder createStringSelectMenu(@NotNull String path, @NotNull ComponentAttributes attributes) {
		return creation.attributed(path, attributes, StringSelectMenu::create);
	}

	@Override
	public @NotNull EntitySelectMenu.Builder createEntitySelectMenu(@NotNull String path, @NotNull EntitySelectMenu.SelectTarget t) {
		return creation.plain(path, id -> EntitySelectMenu.create(id, t));
	}

	@Override
	public @NotNull EntitySelectMenu.Builder createEntitySelectMenu(
			@NotNull String path,
			@NotNull EntitySelectMenu.SelectTarget t,
			@NotNull ComponentAttributes attributes
	) {
		return creation.attributed(path, attributes, id -> EntitySelectMenu.create(id, t));
	}

	@Override
	public @Nullable String getPayload(@NotNull GenericComponentInteractionCreateEvent event) {
		return bindings.payload(event.getComponentId());
	}

	@Override
	public @Nullable String getKey(@NotNull GenericComponentInteractionCreateEvent event) {
		return InteractionPaths.keyOf(event.getComponentId());
	}

	@Override
	public @NotNull ComponentAttributes getAttributes(@NotNull GenericComponentInteractionCreateEvent event) {
		return bindings.attributes(event.getComponentId());
	}

	@Override
	public void bindAttributes(@NotNull String componentId, @NotNull ComponentAttributes attributes) {
		bindings.bind(componentId, attributes);
	}

	@Override
	public void unbindAttributes(@NotNull String componentId) {
		bindings.unbind(componentId);
	}

	@Override
	public <T> void unbindAllByAttribute(@NotNull Key<T> key, @NotNull T value) {
		bindings.unbindAllByAttribute(key, value);
	}

	@Override
	public <E extends GenericComponentInteractionCreateEvent> void registerHandler(
			@NotNull String path,
			@NotNull Class<E> type,
			@NotNull Consumer<E> h
	) {
		handlers.register(path, type, h);
	}

	@Override
	public void unregister(@Nullable String pluginId) {
		if (pluginId == null || pluginId.isBlank()) return;

		String prefix = pluginId + ":";
		long removedHandlers = handlers.remove(prefix);
		long removedPayloads = bindings.removePayloads(prefix);
		long removedAttributes = bindings.removeAttributes(prefix);

		log.debug("Unregistered {} interaction handler(s), {} payload(s) and {} attribute binding(s) for plugin: {}",
				removedHandlers, removedPayloads, removedAttributes, pluginId);
	}
}
