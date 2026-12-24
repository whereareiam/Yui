package me.whereareiam.yui.api.event.journey;

import lombok.Value;
import org.jetbrains.annotations.NotNull;

import java.util.Set;

/**
 * Tells which steps a journey has: published for each journey once every plugin is attached, and again when a plugin
 * that has steps of it is attached later. The plugin a journey belongs to learns from it which steps other
 * plugins brought.
 *
 * <pre>{@code
 * @EventListener
 * public void onSteps(JourneyStepsChangedEvent event) {
 *     if (event.getJourneyId().equals("onboarding")) check(event.getSteps());
 * }
 * }</pre>
 */
@Value
public class JourneyStepsChangedEvent {
	/**
	 * The journey.
	 */
	@NotNull String journeyId;

	/**
	 * The ids of its steps, those of its groups included.
	 */
	@NotNull Set<String> steps;
}
