package me.whereareiam.yui.common.update.check;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.event.update.UpdateLocalNotificationEvent;
import me.whereareiam.yui.api.model.config.settings.UpdaterSettings;
import me.whereareiam.yui.api.model.update.UpdateConfiguration;
import me.whereareiam.yui.api.model.update.UpdateSource;
import me.whereareiam.yui.api.type.update.UpdateWarning;
import me.whereareiam.yui.common.update.UpdateProviderRegistry;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * Checks one component, Yui or a plugin, by the kind of build it runs: a local build is only noticed, a branch
 * build goes to {@link BranchCheck} with the component's dev source and a release to {@link ReleaseCheck} with its
 * release source, each through the provider registered for the source. A source without a provider is not checked.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ComponentCheck {
	private final @NotNull UpdateProviderRegistry providerRegistry;
	private final @NotNull ApplicationEventPublisher eventPublisher;
	private final @NotNull ReleaseCheck releaseCheck;
	private final @NotNull BranchCheck branchCheck;

	/**
	 * Checks a component against the sources it is updated from.
	 *
	 * @param component     the component
	 * @param configuration where its releases and dev builds are
	 * @param settings      what the updater warns about
	 */
	public void check(
			@NotNull CheckedComponent component,
			@NotNull UpdateConfiguration configuration,
			@NotNull UpdaterSettings settings
	) {
		if (configuration.getRelease() == null && configuration.getDev() == null) return;

		switch (VersionMapper.kindOf(component.getVersion())) {
			case LOCAL -> noticeLocalBuild(component, settings);
			case BRANCH -> checkBranch(component, configuration.getDev(), settings);
			case RELEASE -> checkRelease(component, configuration.getRelease(), settings);
		}
	}

	private void noticeLocalBuild(CheckedComponent component, UpdaterSettings settings) {
		if (settings.getWarn().contains(UpdateWarning.LOCAL_BUILDS))
			log.warn("[Updater] You are running a local dev build of {}.", component.getName());

		eventPublisher.publishEvent(new UpdateLocalNotificationEvent(component.getId(), component.getName(), component.getVersion()));
	}

	private void checkBranch(CheckedComponent component, @Nullable UpdateSource source, UpdaterSettings settings) {
		if (source == null) return;

		boolean warn = settings.getWarn().contains(UpdateWarning.DEV_BUILDS);
		providerRegistry.by(source).ifPresent(provider -> branchCheck.check(component, provider, source, warn));
	}

	private void checkRelease(CheckedComponent component, @Nullable UpdateSource source, UpdaterSettings settings) {
		if (source == null) return;

		boolean warn = settings.getWarn().contains(UpdateWarning.UPDATES);
		providerRegistry.by(source).ifPresent(provider -> releaseCheck.check(component, provider, source, warn));
	}
}
