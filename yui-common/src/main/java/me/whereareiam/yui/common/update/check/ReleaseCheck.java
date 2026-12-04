package me.whereareiam.yui.common.update.check;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.event.update.UpdateAvailableEvent;
import me.whereareiam.yui.api.event.update.UpdateCheckFailedEvent;
import me.whereareiam.yui.api.model.update.UpdateSource;
import me.whereareiam.yui.api.update.UpdateProvider;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Checks a release build against the latest release of its source: when a newer one exists, it warns if asked and
 * publishes an {@link UpdateAvailableEvent}. Only plain {@code x.y.z} versions are compared; a failed request
 * publishes an {@link UpdateCheckFailedEvent}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReleaseCheck {
	/** {@code 1.2.3}, without a suffix. */
	private static final Pattern PURE_SEMVER = Pattern.compile("\\d+\\.\\d+\\.\\d+");

	private final @NotNull ApplicationEventPublisher eventPublisher;

	/**
	 * Checks a component against the latest release of its source.
	 *
	 * @param component the component that runs a release
	 * @param provider  the provider of the source
	 * @param source    where its releases are
	 * @param warn      whether an update is warned about in the log
	 */
	public void check(
			@NotNull CheckedComponent component,
			@NotNull UpdateProvider provider,
			@NotNull UpdateSource source,
			boolean warn
	) {
		try {
			Optional<String> latest = provider.fetchLatest(source);
			if (latest.isEmpty()) {
				log.debug("[Updater] No releases found for {}", component.getName());
				return;
			}

			compare(component, latest.get(), warn);
		} catch (IOException ex) {
			log.debug("[Updater] Failed to check for new releases for {}. {}", component.getName(), ex.getMessage());
			eventPublisher.publishEvent(new UpdateCheckFailedEvent(component.getId(), ex));
		}
	}

	private void compare(CheckedComponent component, String latest, boolean warn) {
		String name = component.getName();
		String current = component.getVersion();
		if (!bothPureSemver(current, latest)) {
			log.debug("[Updater] Skipping semver compare for {}: current=\"{}\", latest=\"{}\"", name, current, latest);
			return;
		}

		if (compareSemver(latest, current) <= 0) {
			log.info("[Updater] You are using the latest version of {}.", name);
			return;
		}

		if (warn)
			log.warn("[Updater] The version of {} you are using is outdated. Current: {}, Latest: {}", name, current, latest);

		eventPublisher.publishEvent(new UpdateAvailableEvent(component.getId(), name, current, latest, false));
	}

	/** Whether both versions are plain {@code x.y.z}, without a suffix. */
	static boolean bothPureSemver(@NotNull String a, @NotNull String b) {
		return PURE_SEMVER.matcher(a).matches() && PURE_SEMVER.matcher(b).matches();
	}

	/** Compares two plain {@code x.y.z} versions by their numbers; both must be plain. */
	static int compareSemver(@NotNull String a, @NotNull String b) {
		String[] xa = a.split("\\.");
		String[] xb = b.split("\\.");
		for (int i = 0; i < 3; i++) {
			int diff = Integer.parseInt(xa[i]) - Integer.parseInt(xb[i]);
			if (diff != 0) return diff;
		}

		return 0;
	}
}
