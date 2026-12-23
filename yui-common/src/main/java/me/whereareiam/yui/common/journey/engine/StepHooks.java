package me.whereareiam.yui.common.journey.engine;

import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.journey.definition.descriptor.model.JourneyStepDescriptor;
import me.whereareiam.yui.api.journey.definition.group.JourneyStepDefinition;
import me.whereareiam.yui.api.journey.definition.model.JourneyDefinition;
import me.whereareiam.yui.api.journey.model.JourneyStepContext;
import me.whereareiam.yui.api.journey.session.model.JourneySession;
import org.jetbrains.annotations.NotNull;

import java.util.function.BiConsumer;

/**
 * Tells the steps a member entered that their journey ended. A hook is a plugin's code: one that fails is logged and
 * neither stops the others nor the end of the journey.
 */
@Slf4j
final class StepHooks {
	void completed(@NotNull JourneySession<?> session, @NotNull JourneyDefinition<Object> definition) {
		run(session, definition, "completion", JourneyStepDefinition::onJourneyCompleted);
	}

	void cancelled(@NotNull JourneySession<?> session, @NotNull JourneyDefinition<Object> definition) {
		run(session, definition, "cancellation", JourneyStepDefinition::onJourneyCancelled);
	}

	private void run(
			@NotNull JourneySession<?> session,
			@NotNull JourneyDefinition<Object> definition,
			@NotNull String hook,
			@NotNull BiConsumer<JourneyStepDefinition<Object>, JourneyStepContext<Object>> call
	) {
		JourneyStepContext<Object> context = StepContexts.of(session, null);
		for (JourneyStepDescriptor<Object> step : definition.getSteps()) {
			if (!session.getRuntime().getEnteredSteps().contains(step.getStepId())) continue;

			try {
				call.accept(step.getDefinition(), context);
			} catch (Exception ex) {
				log.warn("Journey {} hook failed for step {}", hook, step.getStepId(), ex);
			}
		}
	}
}
