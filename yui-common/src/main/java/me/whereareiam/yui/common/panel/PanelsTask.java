package me.whereareiam.yui.common.panel;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.LifecycleTask;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Keeps the panels of {@code panels/} once plugins have started, so their controls may name the plugins' actions, and
 * once Yui has made the channels of {@code channels/}, so a panel may be in one of them from the first start on;
 * {@link FilePanels} takes them again on every {@code /yui reload}.
 */
@Component
@RequiredArgsConstructor
class PanelsTask implements LifecycleTask {
	private final @NotNull FilePanels files;

	@Override
	public @NotNull String getName() {
		return "PANELS";
	}

	@Override
	public @NotNull List<String> getDependencies() {
		return List.of("INIT_PLUGINS", "SCAN_JDA_LISTENERS", "SCAN_COMPONENT_LISTENERS", "AUTHORITY");
	}

	@Override
	public @NotNull CompletableFuture<Void> start() {
		files.sync();

		return CompletableFuture.completedFuture(null);
	}

	@Override
	public @NotNull CompletableFuture<Void> stop() {
		return CompletableFuture.completedFuture(null);
	}
}
