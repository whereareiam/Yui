package me.whereareiam.yui.common.panel;

import lombok.RequiredArgsConstructor;
import me.whereareiam.chassis.ExtensionContext;
import me.whereareiam.yui.common.plugin.part.PluginPart;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationContext;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * The panels a plugin keeps through {@link me.whereareiam.yui.api.panel.PanelService}, let go when it stops: their
 * messages stay as they are until it keeps them again.
 */
@Component
@Order(9)
@RequiredArgsConstructor
class PanelPart implements PluginPart {
	private final @NotNull DefaultPanelService panels;

	@Override
	public @NotNull AutoCloseable attach(@NotNull ApplicationContext plugin, @NotNull ExtensionContext extension) {
		String id = extension.descriptor().getId();

		return () -> panels.release(id);
	}
}
