package me.whereareiam.yui.common.journey.engine;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.journey.model.JourneyInstruction;
import me.whereareiam.yui.api.journey.model.JourneyPolicyDecision;
import me.whereareiam.yui.api.journey.session.model.JourneySession;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.CompletableFuture;

/**
 * Where a journey stands after one move of the engine: it goes on from a step with an instruction, it asks
 * whether to enter a step, or it stopped, waiting for a signal or ended.
 *
 * @param <S> journey state type
 */
sealed interface Turn<S> {
	/**
	 * @return the session as the move left it
	 */
	@NotNull JourneySession<S> getSession();

	/**
	 * The journey goes on: the instruction of a step, to follow next.
	 *
	 * @param <S> journey state type
	 */
	@Getter
	@RequiredArgsConstructor
	final class Next<S> implements Turn<S> {
		private final @NotNull JourneySession<S> session;
		private final @Nullable String stepId;
		private final @NotNull JourneyInstruction instruction;
		private final int depth;
	}

	/**
	 * The journey asked its configuration whether to enter a step, and stays where it is until that is decided.
	 *
	 * @param <S> journey state type
	 */
	@Getter
	@RequiredArgsConstructor
	final class Deciding<S> implements Turn<S> {
		private final @NotNull JourneySession<S> session;
		private final @NotNull String stepId;
		private final @NotNull CompletableFuture<JourneyPolicyDecision> decision;
		private final int depth;
	}

	/**
	 * The journey stopped for now or for good.
	 *
	 * @param <S> journey state type
	 */
	@Getter
	@RequiredArgsConstructor
	final class Stop<S> implements Turn<S> {
		private final @NotNull JourneySession<S> session;
	}
}
