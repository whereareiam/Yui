package me.whereareiam.yui.common.journey.engine;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.yui.api.model.journey.JourneySignal;
import me.whereareiam.yui.api.model.journey.JourneyStepContext;
import me.whereareiam.yui.api.model.journey.session.JourneySession;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Makes the context a step's code is called with. A definition is registered untyped, so the session is handed to
 * it as one of {@code Object} state.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class StepContexts {
	@SuppressWarnings("unchecked")
	static @NotNull JourneyStepContext<Object> of(@NotNull JourneySession<?> session, @Nullable JourneySignal signal) {
		return new JourneyStepContext<>((JourneySession<Object>) session, signal);
	}
}
