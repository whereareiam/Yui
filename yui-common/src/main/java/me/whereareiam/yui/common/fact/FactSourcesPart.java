package me.whereareiam.yui.common.fact;

import lombok.RequiredArgsConstructor;
import me.whereareiam.chassis.ExtensionContext;
import me.whereareiam.yui.api.fact.FactSource;
import me.whereareiam.yui.common.plugin.part.PluginPart;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationContext;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * A plugin's {@link FactSource}s, beans of its own context, which Yui asks while the plugin runs.
 */
@Component
@Order(11)
@RequiredArgsConstructor
class FactSourcesPart implements PluginPart {
	private final @NotNull FactSources sources;

	@Override
	public @NotNull AutoCloseable attach(@NotNull ApplicationContext plugin, @NotNull ExtensionContext extension) {
		List<FactSource> owned = List.copyOf(plugin.getBeansOfType(FactSource.class).values());
		sources.add(owned);

		return () -> sources.remove(owned);
	}
}
