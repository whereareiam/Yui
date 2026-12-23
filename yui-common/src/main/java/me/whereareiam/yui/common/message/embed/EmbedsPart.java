package me.whereareiam.yui.common.message.embed;

import lombok.RequiredArgsConstructor;
import me.whereareiam.chassis.ExtensionContext;
import me.whereareiam.yui.api.message.embed.EmbedChoices;
import me.whereareiam.yui.api.message.embed.EmbedDefaults;
import me.whereareiam.yui.api.style.embed.model.config.Embed;
import me.whereareiam.yui.common.plugin.OwnBeans;
import me.whereareiam.yui.common.plugin.part.PluginPart;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationContext;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A plugin's own embeds (its {@link EmbedDefaults}), under its id ({@code feeds:issue}), which {@code style/embeds.yml}
 * changes as it changes Yui's, and the embeds its files choose for its messages ({@link EmbedChoices}). They are checked
 * as the plugin starts, with every embed that waited for them, and go with it.
 */
@Component
@Order(7)
@RequiredArgsConstructor
class EmbedsPart implements PluginPart {
	private final @NotNull ConfiguredEmbeds embeds;

	@Override
	public @NotNull AutoCloseable attach(@NotNull ApplicationContext plugin, @NotNull ExtensionContext extension) {
		String id = extension.descriptor().getId();
		Map<String, Embed> own = new LinkedHashMap<>();
		for (EmbedDefaults defaults : OwnBeans.of(plugin, EmbedDefaults.class)) own.putAll(defaults.embeds());

		embeds.add(id, own, OwnBeans.of(plugin, EmbedChoices.class));

		return () -> embeds.remove(id);
	}
}
