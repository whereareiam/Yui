package me.whereareiam.yui.api;

import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Declarative application lifecycle task.
 * Supports startup (start) and shutdown (stop) phases using the same
 * dependency model to avoid duplicated orchestration code.
 */
public interface LifecycleTask {
	@NotNull String getName();

	default @NotNull Collection<String> getDependencies() {
		return List.of();
	}

	default boolean shouldRun() {
		return true;
	}

	@NotNull CompletableFuture<Void> start();

	default @NotNull CompletableFuture<Void> stop() {
		return CompletableFuture.completedFuture(null);
	}
}
