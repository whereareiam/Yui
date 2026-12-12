package me.whereareiam.yui.common.initialization;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.LifecycleTask;
import me.whereareiam.yui.api.Registry;
import me.whereareiam.yui.common.scanner.JourneyAnnotationScanner;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * The startup task that registers the journey steps, groups and configurations of Yui's own context, once the
 * plugins are loaded; a plugin's own journeys are registered when the plugin starts.
 */
@Component
@RequiredArgsConstructor
public class ScanJourneysTask implements LifecycleTask {
	private final @NotNull JourneyAnnotationScanner scanner;
	private final @NotNull ApplicationContext ctx;
	private final @NotNull Registry<LifecycleTask> lifecycleRegistry;

	@PostConstruct
	public void registerSelf() {
		lifecycleRegistry.register(this);
	}

	@Override
	public String getName() {
		return "SCAN_JOURNEYS";
	}

	@Override
	public List<String> getDependencies() {
		return List.of("INIT_PLUGINS");
	}

	@Override
	public CompletableFuture<Void> start() {
		scanner.scan(ctx);
		return CompletableFuture.completedFuture(null);
	}
}
