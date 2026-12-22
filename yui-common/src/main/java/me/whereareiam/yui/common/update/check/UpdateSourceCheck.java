package me.whereareiam.yui.common.update.check;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.model.update.UpdateConfiguration;
import me.whereareiam.yui.api.model.update.UpdateSource;
import me.whereareiam.yui.api.type.update.UpdateWarning;
import me.whereareiam.yui.common.update.UpdateProviderRegistry;
import me.whereareiam.yui.installation.api.model.config.UpdaterSettings;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

/**
 * Checks one component, Yui or a plugin, against the update source of the kind of build it runs: a release against
 * its release source, a pre-release, development builds among them, against its dev source, each through
 * {@link VersionCheck} and the provider registered for the source. A source without a provider, or a version that is not
 * semantic, is not checked.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UpdateSourceCheck {
	private final @NotNull UpdateProviderRegistry providerRegistry;
	private final @NotNull VersionCheck versionCheck;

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
		VersionKind kind = VersionMapper.kindOf(component.getVersion());
		switch (kind) {
			case RELEASE -> check(component, configuration.getRelease(), kind, settings.getWarn().contains(UpdateWarning.UPDATES));
			case PRE_RELEASE -> check(component, configuration.getDev(), kind, settings.getWarn().contains(UpdateWarning.DEV_BUILDS));
			case UNVERSIONED -> log.debug("[Updater] {} runs {}, no semantic version", component.getName(), component.getVersion());
		}
	}

	private void check(CheckedComponent component, @Nullable UpdateSource source, VersionKind kind, boolean warn) {
		if (source == null) return;

		providerRegistry.by(source).ifPresent(provider -> versionCheck.check(component, provider, source, kind, warn));
	}
}
