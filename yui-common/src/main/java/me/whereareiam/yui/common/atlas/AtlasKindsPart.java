package me.whereareiam.yui.common.atlas;

import lombok.RequiredArgsConstructor;
import me.whereareiam.chassis.ExtensionContext;
import me.whereareiam.yui.api.atlas.AtlasKind;
import me.whereareiam.yui.common.plugin.PluginContexts;
import me.whereareiam.yui.common.plugin.part.PluginPart;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationContext;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * A plugin's own Atlas kinds, its {@link AtlasKind} beans, known while it runs.
 */
@Component
@Order(7)
@RequiredArgsConstructor
class AtlasKindsPart implements PluginPart {
	private final @NotNull AtlasKinds kinds;
	private final @NotNull PluginContexts contexts;

	@Override
	public @NotNull AutoCloseable attach(@NotNull ApplicationContext plugin, @NotNull ExtensionContext extension) {
		List<AtlasKind> owned = contexts.ownBeans(plugin, extension, AtlasKind.class);
		owned.forEach(kinds::register);

		return () -> owned.forEach(kinds::unregister);
	}
}
