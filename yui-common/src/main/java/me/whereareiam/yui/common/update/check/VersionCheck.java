package me.whereareiam.yui.common.update.check;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.chassis.model.Version;
import me.whereareiam.yui.api.event.update.UpdateAvailableEvent;
import me.whereareiam.yui.api.event.update.UpdateCheckFailedEvent;
import me.whereareiam.yui.api.model.update.UpdateSource;
import me.whereareiam.yui.api.update.UpdateProvider;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Optional;

/**
 * Compares a component's version with the newest published one of its kind: a release with the latest release, a
 * pre-release with the newest pre-release, by semantic version precedence. A newer one publishes an
 * {@link UpdateAvailableEvent}, and is warned about if asked; a failed request publishes an
 * {@link UpdateCheckFailedEvent}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class VersionCheck {
	private final @NotNull ApplicationEventPublisher eventPublisher;

	/**
	 * @param component the component
	 * @param provider  the provider of the source
	 * @param source    where its versions are published
	 * @param kind      what the component runs, a release or a pre-release
	 * @param warn      whether a newer version is warned about in the log
	 */
	public void check(
			@NotNull CheckedComponent component,
			@NotNull UpdateProvider provider,
			@NotNull UpdateSource source,
			@NotNull VersionKind kind,
			boolean warn
	) {
		boolean preRelease = kind == VersionKind.PRE_RELEASE;
		try {
			Optional<String> latest = preRelease ? provider.fetchLatestPreRelease(source) : provider.fetchLatest(source);
			latest.ifPresentOrElse(
					version -> compare(component, version, preRelease, warn),
					() -> log.debug("[Updater] Nothing published to compare {} with", component.getName())
			);
		} catch (IOException exception) {
			log.debug("[Updater] Failed to check for updates of {}. {}", component.getName(), exception.getMessage());
			eventPublisher.publishEvent(new UpdateCheckFailedEvent(component.getId(), exception));
		}
	}

	private void compare(CheckedComponent component, String latest, boolean preRelease, boolean warn) {
		Optional<Version> published = VersionMapper.parse(latest);
		Optional<Version> current = VersionMapper.parse(component.getVersion());
		if (published.isEmpty() || current.isEmpty() || published.get().compareTo(current.get()) <= 0) {
			log.info("[Updater] You are using the latest {} of {}.", preRelease ? "dev build" : "version", component.getName());
			return;
		}

		String version = published.get().toString();
		String kind = preRelease ? "dev build" : "version";
		if (warn) log.warn("[Updater] A newer {} of {} is available: {}", kind, component.getName(), version);

		eventPublisher.publishEvent(new UpdateAvailableEvent(
				component.getId(),
				component.getName(),
				component.getVersion(),
				version,
				preRelease
		));
	}
}
