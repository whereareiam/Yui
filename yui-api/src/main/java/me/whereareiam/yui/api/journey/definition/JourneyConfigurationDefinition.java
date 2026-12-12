package me.whereareiam.yui.api.journey.definition;

import me.whereareiam.yui.api.model.journey.session.JourneyPosition;
import me.whereareiam.yui.api.model.journey.session.JourneySessionRequest;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Optional journey-level configuration contract.
 */
public interface JourneyConfigurationDefinition {
	/**
	 * Provides preferred session store id for this journey.
	 *
	 * @return store id or {@code null} to use default resolution
	 */
	default @Nullable String sessionStore() {
		return null;
	}

	/**
	 * Rebuilds a journey that ran when Yui stopped. Yui keeps only where a journey stands ({@link JourneyPosition}); once
	 * every plugin is attached it asks the journey's configuration for the request that starts it again, and enters the
	 * journey at the step it stood on, keeping when it began and when the member last answered. The state is rebuilt from
	 * what the plugin keeps itself, such as the member's conversation, which Yui takes up again when it is opened.
	 *
	 * <pre>{@code
	 * public CompletableFuture<Optional<JourneySessionRequest<?>>> resume(JourneyPosition position) {
	 *     return conversations.open(ID, List.of(position.getParticipantId()), options)
	 *             .thenApply(conversation -> Optional.of(JourneySessionRequest
	 *                     .builder(ID, position.getParticipantId(), MyState.class, new MyState(conversation))
	 *                     .build()));
	 * }
	 * }</pre>
	 *
	 * @param position where the journey stood
	 * @return the request that starts it again, or empty to let it end without a trace; the default ends it
	 */
	default @NotNull CompletableFuture<Optional<JourneySessionRequest<?>>> resume(@NotNull JourneyPosition position) {
		return CompletableFuture.completedFuture(Optional.empty());
	}
}
