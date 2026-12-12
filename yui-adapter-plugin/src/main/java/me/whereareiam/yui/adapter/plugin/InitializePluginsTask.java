package me.whereareiam.yui.adapter.plugin;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.adapter.plugin.PluginHost;
import me.whereareiam.yui.api.LifecycleTask;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * The step of Yui's startup that starts the plugins, once the roles are in sync, so that a plugin finds Yui ready when
 * its context starts. {@link PluginHost} does the starting.
 */
@Component
@RequiredArgsConstructor
public class InitializePluginsTask implements LifecycleTask {
	private final @NotNull PluginHost plugins;

	@Override
	public String getName() {
		return "INIT_PLUGINS";
	}

	@Override
	public List<String> getDependencies() {
		return List.of("SYNC_ROLES");
	}

	@Override
	public CompletableFuture<Void> start() {
		plugins.start();
		return CompletableFuture.completedFuture(null);
	}
}
