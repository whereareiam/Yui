package me.whereareiam.yui.common.initialization;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.LifecycleTask;
import me.whereareiam.yui.common.action.ActionScanner;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

/**
 * The startup task that offers the actions of Yui's own context; a plugin's are offered when the plugin starts.
 */
@Component
@RequiredArgsConstructor
public class ScanActionsTask implements LifecycleTask {
	private final @NotNull ActionScanner scanner;

	@Override
	public @NotNull String getName() {
		return "SCAN_ACTIONS";
	}

	@Override
	public @NotNull CompletableFuture<Void> start() {
		scanner.scan();
		return CompletableFuture.completedFuture(null);
	}
}
