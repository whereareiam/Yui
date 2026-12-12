package me.whereareiam.yui.common.plugin.part;

import lombok.RequiredArgsConstructor;
import me.whereareiam.chassis.ExtensionContext;
import me.whereareiam.yui.api.Constants;
import me.whereareiam.yui.api.plugin.YuiPlugin;
import me.whereareiam.yui.common.message.PluginTextLayers;
import me.whereareiam.yui.common.plugin.PluginContexts;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationContext;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.util.ClassUtils;

/**
 * A plugin's texts: the defaults of the messages its jar declares, found through its main class, and
 * {@code plugins/<id>/messages/<locale>/}, under its id.
 */
@Component
@Order(1)
@RequiredArgsConstructor
class TextsPart implements PluginPart {
	private final @NotNull PluginTextLayers texts;
	private final @NotNull PluginContexts contexts;

	@Override
	public AutoCloseable attach(ApplicationContext plugin, ExtensionContext extension) {
		String id = extension.descriptor().getId();
		Class<?> main = contexts.ownBeans(plugin, extension, YuiPlugin.class).stream()
				.map(ClassUtils::getUserClass)
				.findFirst()
				.orElseThrow(() -> new IllegalStateException("'" + id + "' has no main class with @Plugin"));

		texts.add(id, main, extension.dataFolder().resolve(Constants.Structure.messagesDir));

		return () -> texts.remove(id);
	}
}
