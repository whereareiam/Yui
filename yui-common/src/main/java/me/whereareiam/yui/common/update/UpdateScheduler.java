package me.whereareiam.yui.common.update;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.chassis.model.ExtensionDescriptor;
import me.whereareiam.chassis.model.InstalledExtension;
import me.whereareiam.yui.api.BuildConfig;
import me.whereareiam.yui.api.Registry;
import me.whereareiam.yui.api.Reloadable;
import me.whereareiam.yui.api.model.config.settings.Settings;
import me.whereareiam.yui.api.model.config.settings.UpdaterSettings;
import me.whereareiam.yui.api.model.update.UpdateConfiguration;
import me.whereareiam.yui.api.model.update.UpdateSource;
import me.whereareiam.yui.api.plugin.PluginManager;
import me.whereareiam.yui.api.type.update.UpdateCheck;
import me.whereareiam.yui.common.update.check.CheckedComponent;
import me.whereareiam.yui.common.update.check.ComponentCheck;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.ScheduledFuture;

/**
 * Scheduler for checking updates to the core framework and plugins.
 * Implements Reloadable to reschedule when settings change. Each component is checked by {@link ComponentCheck}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UpdateScheduler implements Reloadable {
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
	private final @NotNull Registry<Reloadable> reloadableRegistry;
	private final @NotNull ComponentCheck componentCheck;
	private final ThreadPoolTaskScheduler taskScheduler = newTaskScheduler();

	private ScheduledFuture<?> scheduledTask;

	@PostConstruct
	public void registerSelf() {
		reloadableRegistry.register(this);
	}

	/**
	 * Starts the update scheduler based on settings configuration.
	 */
	public void start() {
		Settings settings = settingsProvider.getObject();
		UpdaterSettings cfg = settings.getUpdater();

		if (cfg.getCheck().isEmpty() || cfg.getInterval().getSeconds() <= 0) {
			log.debug("[Updater] Update checking is disabled");
			return;
		}

		Duration interval = Duration.ofSeconds(cfg.getInterval().getSeconds());
		Instant startTime = Instant.now();

		// Schedule periodic check
		scheduledTask = taskScheduler.scheduleWithFixedDelay(
				this::scheduledCheck,
				startTime,
				interval
		);

		log.debug("[Updater] Update scheduler started with interval: {}", cfg.getInterval());
	}

	/**
	 * Stops the update scheduler.
	 */
	public void stop() {
		if (scheduledTask != null && !scheduledTask.isCancelled()) {
			scheduledTask.cancel(false);
			log.debug("[Updater] Update scheduler stopped");
		}
	}

	/**
	 * Reloads the update scheduler with new settings.
	 * Stops the current schedule and starts a new one with updated interval.
	 */
	@Override
	public void reload() {
		log.debug("[Updater] Reloading update scheduler");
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

		componentCheck.check(new CheckedComponent(CORE_COMPONENT_ID, "Yui", BuildConfig.VERSION), CORE_SPEC, cfg);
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
		componentCheck.check(plugin, updateConfig, cfg);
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

	private static ThreadPoolTaskScheduler newTaskScheduler() {
		ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
		scheduler.setPoolSize(1);
		scheduler.setThreadNamePrefix("update-scheduler-");
		scheduler.initialize();

		return scheduler;
	}
}
