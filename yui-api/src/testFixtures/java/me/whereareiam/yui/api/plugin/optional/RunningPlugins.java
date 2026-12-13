package me.whereareiam.yui.api.plugin.optional;

import me.whereareiam.chassis.model.InstalledExtension;
import me.whereareiam.chassis.type.ExtensionState;
import me.whereareiam.yui.api.model.update.UpdateConfiguration;
import me.whereareiam.yui.api.plugin.PluginManager;
import org.jetbrains.annotations.NotNull;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * {@link me.whereareiam.yui.api.plugin.PluginManager} without Chassis, for the tests of what depends on which plugins
 * run: the given plugins run, and no other is installed. It changes nothing.
 */
public final class RunningPlugins implements PluginManager {
	private final Set<String> running;

	/**
	 * @param running the ids of the plugins that run
	 */
	public RunningPlugins(@NotNull Set<String> running) {
		this.running = Set.copyOf(running);
	}

	@Override
	public @NotNull List<InstalledExtension> plugins() {
		return running.stream().map(RunningPlugins::plugin).toList();
	}

	@Override
	public @NotNull Optional<InstalledExtension> find(@NotNull String id) {
		return running.contains(id) ? Optional.of(plugin(id)) : Optional.empty();
	}

	@Override
	public @NotNull InstalledExtension enable(@NotNull String id) {
		throw new UnsupportedOperationException("RunningPlugins changes nothing");
	}

	@Override
	public @NotNull InstalledExtension disable(@NotNull String id) {
		throw new UnsupportedOperationException("RunningPlugins changes nothing");
	}

	@Override
	public @NotNull InstalledExtension reload(@NotNull String id) {
		throw new UnsupportedOperationException("RunningPlugins changes nothing");
	}

	@Override
	public @NotNull List<InstalledExtension> rescan() {
		return plugins();
	}

	@Override
	public @NotNull Optional<UpdateConfiguration> updater(@NotNull String id) {
		return Optional.empty();
	}

	private static InstalledExtension plugin(String id) {
		return InstalledExtension.builder().id(id).jar(Path.of(id + ".jar")).state(ExtensionState.ENABLED).build();
	}
}
