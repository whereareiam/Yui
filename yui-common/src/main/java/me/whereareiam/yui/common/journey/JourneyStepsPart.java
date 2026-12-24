package me.whereareiam.yui.common.journey;

import lombok.RequiredArgsConstructor;
import me.whereareiam.chassis.ExtensionContext;
import me.whereareiam.yui.api.LifecycleTask;
import me.whereareiam.yui.api.event.journey.JourneyStepsChangedEvent;
import me.whereareiam.yui.api.journey.definition.descriptor.model.JourneyStepDescriptor;
import me.whereareiam.yui.api.journey.definition.model.JourneyDefinition;
import me.whereareiam.yui.common.plugin.part.PluginPart;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * Tells which steps each journey has: of every journey once all plugins are attached, and of the journeys a plugin
 * joined when it is attached after that. It comes after the plugin's own listeners, so the plugin hears it too.
 */
@Component
@Order(14)
@RequiredArgsConstructor
public class JourneyStepsPart implements PluginPart, LifecycleTask {
	private final @NotNull JourneyDefinitionRegistry journeys;
	private final @NotNull ApplicationEventPublisher events;
	private volatile boolean started;

	@Override
	public @NotNull String getName() {
		return "TELL_JOURNEY_STEPS";
	}

	@Override
	public @NotNull Collection<String> getDependencies() {
		return List.of("SCAN_JOURNEYS");
	}

	@Override
	public @NotNull CompletableFuture<Void> start() {
		started = true;
		tell(journeys.all().stream().map(JourneyDefinition::getJourneyId).toList());

		return CompletableFuture.completedFuture(null);
	}

	@Override
	public @NotNull AutoCloseable attach(@NotNull ApplicationContext plugin, @NotNull ExtensionContext extension) {
		tell(journeys.joinedBy(plugin));

		return () -> {
		};
	}

	private void tell(Collection<String> changed) {
		if (!started) return;

		changed.forEach(journey -> events.publishEvent(new JourneyStepsChangedEvent(journey, steps(journey))));
	}

	private Set<String> steps(String journey) {
		return journeys.get(journey).stream()
				.flatMap(definition -> definition.getSteps().stream())
				.map(JourneyStepDescriptor::getStepId)
				.collect(Collectors.toUnmodifiableSet());
	}
}
