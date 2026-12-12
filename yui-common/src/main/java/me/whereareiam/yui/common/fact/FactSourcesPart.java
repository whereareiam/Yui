package me.whereareiam.yui.common.fact;

import lombok.RequiredArgsConstructor;
import me.whereareiam.chassis.ExtensionContext;
import me.whereareiam.yui.api.fact.FactSource;
import me.whereareiam.yui.common.plugin.PluginContexts;
import me.whereareiam.yui.common.plugin.part.PluginPart;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationContext;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * A plugin's own {@link FactSource}s, not those its dependencies hand it, which Yui asks while the plugin runs.
 */
@Component
@Order(11)
@RequiredArgsConstructor
class FactSourcesPart implements PluginPart {
	private final @NotNull FactSources sources;
	private final @NotNull PluginContexts contexts;

	@Override
	public @NotNull AutoCloseable attach(@NotNull ApplicationContext plugin, @NotNull ExtensionContext extension) {
		List<FactSource> owned = List.copyOf(contexts.ownBeans(plugin, extension, FactSource.class));
		sources.add(owned);

		return () -> sources.remove(owned);
	}
}
