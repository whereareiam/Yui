package me.whereareiam.yui.common.journey.engine;

import me.whereareiam.yui.api.journey.definition.descriptor.model.JourneyStepDescriptor;
import me.whereareiam.yui.api.journey.definition.model.JourneyDefinition;
import me.whereareiam.yui.api.journey.model.JourneyInstruction;
import me.whereareiam.yui.api.journey.model.JourneySignal;
import me.whereareiam.yui.api.journey.session.JourneySessionService;
import me.whereareiam.yui.api.journey.session.model.JourneySession;
import me.whereareiam.yui.api.journey.type.JourneyStatus;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * Moves journey sessions through their definition's steps: starts them, hands a signal to the step a session waits
 * on and cancels them. Each call returns the session as it left it, which the caller keeps in place of the one it
 * passed; the session is also kept in its store whenever it changes. The work is done by the parts beside it:
 * {@link JourneyRun} follows the steps' instructions, {@link StepEntry} enters a step and {@link JourneyEnding} ends
 * a journey. Callers hold the session's lock.
 */
@Component
public class JourneyEngine {
	static final int MAX_TRANSITION_DEPTH = 256;

	private final @NotNull JourneyRun run;
	private final @NotNull JourneyEnding ending;

	/**
	 * @param sessionService where sessions are kept
	 * @param eventPublisher where the journey's events go
	 */
	public JourneyEngine(@NotNull JourneySessionService sessionService, @NotNull ApplicationEventPublisher eventPublisher) {
		this.ending = new JourneyEnding(sessionService, eventPublisher);
		this.run = new JourneyRun(sessionService, eventPublisher, ending, new StepEntry(sessionService, eventPublisher, ending));
	}

	/**
	 * Starts a new session on the journey's first step.
	 *
	 * @param session    the session created for the journey
	 * @param definition the journey
	 * @param <S>        journey state type
	 * @return the session once it waits, for a signal or a decision, or ended
	 */
	public <S> @NotNull JourneySession<S> start(@NotNull JourneySession<S> session, @NotNull JourneyDefinition<Object> definition) {
		return run.run(session, definition, null, JourneyInstruction.next());
	}

	/**
	 * Hands a signal to the step the session is on and follows what the step answers. A session that is neither
	 * running nor waiting is returned as it is.
	 *
	 * @param session    the session signalled
	 * @param definition its journey
	 * @param signal     the signal
	 * @param <S>        journey state type
	 * @return the session once it waits again, for a signal or a decision, or ended
	 */
	/**
	 * Starts a journey again at the step it stood on, or from its beginning when the step is gone.
	 */
	public <S> @NotNull JourneySession<S> resume(
			@NotNull JourneySession<S> session,
			@NotNull JourneyDefinition<Object> definition,
			@NotNull String stepId
	) {
		JourneyInstruction first = definition.findStep(stepId).isPresent() ? JourneyInstruction.goTo(stepId) : JourneyInstruction.next();

		return run.run(session, definition, null, first);
	}

	public <S> @NotNull JourneySession<S> signal(
			@NotNull JourneySession<S> session,
			@NotNull JourneyDefinition<Object> definition,
			@NotNull JourneySignal signal
	) {
		JourneyStatus status = session.getLifecycle().getStatus();
		if (status != JourneyStatus.WAITING && status != JourneyStatus.RUNNING) return session;

		String currentStepId = session.getLifecycle().getCurrentStepId();
		JourneyStepDescriptor<Object> step = definition.findStep(currentStepId)
				.orElseThrow(() -> new IllegalStateException("Current step not found: " + currentStepId));

		JourneyInstruction instruction = step.getDefinition().onSignal(StepContexts.of(session, signal), signal);

		return run.run(session, definition, currentStepId, instruction);
	}

	/**
	 * Cancels a session: the steps it entered hear of it, and it is removed.
	 *
	 * @param session    the session cancelled
	 * @param definition its journey
	 * @param <S>        journey state type
	 * @return the cancelled session
	 */
	public <S> @NotNull JourneySession<S> cancel(@NotNull JourneySession<S> session, @NotNull JourneyDefinition<Object> definition) {
		return ending.cancel(session, definition).getSession();
	}
}
