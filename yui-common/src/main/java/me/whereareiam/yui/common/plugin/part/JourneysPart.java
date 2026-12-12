package me.whereareiam.yui.common.plugin.part;

import lombok.RequiredArgsConstructor;
import me.whereareiam.chassis.ExtensionContext;
import me.whereareiam.yui.common.journey.JourneyDefinitionRegistry;
import me.whereareiam.yui.common.journey.position.JourneyResumption;
import me.whereareiam.yui.common.scanner.JourneyAnnotationScanner;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationContext;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * A plugin's journeys. Those it configures resume when it attaches after Yui started, and are put aside, keeping where
 * they stood, when it stops.
 */
@Component
@Order(5)
@RequiredArgsConstructor
class JourneysPart implements PluginPart {
	private final @NotNull JourneyAnnotationScanner scanner;
	private final @NotNull JourneyDefinitionRegistry journeys;
	private final @NotNull JourneyResumption resumption;

	@Override
	public AutoCloseable attach(ApplicationContext plugin, ExtensionContext extension) {
		scanner.scan(plugin);
		Set<String> configured = journeys.configuredBy(plugin);
		resumption.attached(configured);

		return () -> {
			resumption.suspend(configured);
			journeys.unregisterByContext(plugin);
		};
	}
}