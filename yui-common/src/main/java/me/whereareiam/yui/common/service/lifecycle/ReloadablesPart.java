package me.whereareiam.yui.common.service.lifecycle;

import lombok.RequiredArgsConstructor;
import me.whereareiam.chassis.ExtensionContext;
import me.whereareiam.yui.api.Reloadable;
import me.whereareiam.yui.common.plugin.PluginContexts;
import me.whereareiam.yui.common.plugin.part.PluginPart;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationContext;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * A plugin's own {@link Reloadable} beans, its configuration providers among them, which {@code /yui reload} reloads
 * while the plugin runs.
 */
@Component
@Order(9)
@RequiredArgsConstructor
class ReloadablesPart implements PluginPart {
	private final @NotNull ReloadableRegistry reloadables;
	private final @NotNull PluginContexts contexts;

	@Override
	public @NotNull AutoCloseable attach(@NotNull ApplicationContext plugin, @NotNull ExtensionContext extension) {
		List<Reloadable> own = contexts.ownBeans(plugin, extension, Reloadable.class);
		own.forEach(reloadables::register);

		return () -> own.forEach(reloadables::unregister);
	}
}
