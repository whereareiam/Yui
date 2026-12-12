package me.whereareiam.yui.common.update;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.chassis.model.ExtensionDescriptor;
import me.whereareiam.chassis.model.InstalledExtension;
import me.whereareiam.yui.api.BuildConfig;
import me.whereareiam.yui.api.Reloadable;
import me.whereareiam.yui.api.model.config.settings.Settings;
import me.whereareiam.yui.api.model.config.settings.UpdaterSettings;
import me.whereareiam.yui.api.model.update.UpdateConfiguration;
import me.whereareiam.yui.api.model.update.UpdateSource;
import me.whereareiam.yui.api.plugin.PluginManager;
import me.whereareiam.yui.api.scheduler.ScheduledJob;
import me.whereareiam.yui.api.scheduler.Scheduler;
import me.whereareiam.yui.api.type.update.UpdateCheck;
import me.whereareiam.yui.common.update.check.CheckedComponent;
import me.whereareiam.yui.common.update.check.UpdateSourceCheck;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Optional;

/**
 * Checks for updates to Yui and its plugins, at once and then every {@code updater.interval} of {@code settings.yml},
 * on Yui's {@link Scheduler}, again from the start when the settings are reloaded. Each component is checked by
 * {@link UpdateSourceCheck}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UpdateChecks implements Reloadable {
	private static final String CORE_COMPONENT_ID = "yui";

	/**
	 * Core framework: dev via GitHub (for testing with commits)
	 */
	private static final UpdateConfiguration CORE_SPEC = new UpdateConfiguration(
			new UpdateSource("github", "whereareiam/Yui"), // release
			new UpdateSource("github", "whereareiam/Yui")  // dev
	);

	private final @NotNull ObjectProvider<Settings> settingsProvider;
	private final @NotNull PluginManager pluginManager;
	private final @NotNull UpdateSourceCheck sourceCheck;
	private final @NotNull Scheduler scheduler;
	private volatile @Nullable ScheduledJob checks;

	/**
	 * Starts checking, as {@code updater} says: never without anything to check or without an interval.
	 */
	public void start() {
		Settings settings = settingsProvider.getObject();
		UpdaterSettings cfg = settings.getUpdater();

		if (cfg.getCheck().isEmpty() || cfg.getInterval().getSeconds() <= 0) {
			log.debug("[Updater] Update checking is disabled");
			return;
		}

		Duration interval = Duration.ofSeconds(cfg.getInterval().getSeconds());
		checks = scheduler.every("check for updates", Duration.ZERO, interval, this::scheduledCheck);
		log.debug("[Updater] Checking for updates every {}", cfg.getInterval());
	}

	/**
	 * Stops checking.
	 */
	public void stop() {
		ScheduledJob running = checks;
		if (running != null) running.cancel();
	}

	/**
	 * Starts checking again, at the interval the reloaded settings give.
	 */
	@Override
	public void reload() {
		stop();
		start();
	}

	/**
	 * Scheduled update check.
	 */
	private void scheduledCheck() {
		Settings settings = settingsProvider.getObject();
		UpdaterSettings cfg = settings.getUpdater();
		if (cfg == null) return;

		if (cfg.getCheck().contains(UpdateCheck.YUI))
			checkCoreUpdates();

		if (cfg.getCheck().contains(UpdateCheck.PLUGINS))
			checkAllPluginUpdates();
	}

	/**
	 * Checks for core framework updates.
	 */
	public void checkCoreUpdates() {
		Settings settings = settingsProvider.getObject();
		UpdaterSettings cfg = settings.getUpdater();
		if (cfg == null) return;

		sourceCheck.check(new CheckedComponent(CORE_COMPONENT_ID, "Yui", BuildConfig.VERSION), CORE_SPEC, cfg);
	}

	/**
	 * Checks for updates to a specific plugin.
	 *
	 * @param pluginId the plugin ID
	 */
	public void checkPluginUpdates(@NotNull String pluginId) {
		Settings settings = settingsProvider.getObject();
		UpdaterSettings cfg = settings.getUpdater();
		if (cfg == null) return;

		Optional<ExtensionDescriptor> found = pluginManager.find(pluginId).map(InstalledExtension::getDescriptor);
		if (found.isEmpty()) {
			log.warn("[Updater] Plugin '{}' not found", pluginId);
			return;
		}

		ExtensionDescriptor descriptor = found.get();
		UpdateConfiguration updateConfig = pluginManager.updater(pluginId).orElse(null);

		if (updateConfig == null) {
			log.debug("[Updater] Plugin '{}' has no update configuration", pluginId);
			return;
		}

		CheckedComponent plugin = new CheckedComponent("plugin_" + pluginId, descriptor.getName(), descriptor.getVersion().toString());
		sourceCheck.check(plugin, updateConfig, cfg);
	}

	/**
	 * Checks for updates to all loaded plugins.
	 */
	public void checkAllPluginUpdates() {
		pluginManager.plugins().stream()
				.map(InstalledExtension::getId)
				.filter(id -> pluginManager.updater(id).isPresent())
				.forEach(this::checkPluginUpdates);
	}
}
