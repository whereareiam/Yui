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
import java.util.List;

/**
 * Checks a branch build, {@code <branch>-<commit>}, against the latest commits of its source: it counts the commits
 * made after the build's and, when there are any, warns if asked and publishes an {@link UpdateAvailableEvent} of a
 * dev build. A failed request publishes an {@link UpdateCheckFailedEvent}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BranchCheck {
	/** How many of the latest commits are read to find the build's. */
	private static final int BRANCH_UPDATE_LIMIT = 50;

	/** The label of a branch build whose version names no branch. */
	private static final String DEFAULT_BRANCH_LABEL = "dev";

	private static final int SHORT_SHA_LENGTH = 7;

	private final @NotNull ApplicationEventPublisher eventPublisher;

	/**
	 * Checks a component against the latest commits of its source.
	 *
	 * @param component the component that runs a branch build
	 * @param provider  the provider of the source
	 * @param source    where its commits are
	 * @param warn      whether a build behind is warned about in the log
	 */
	public void check(
			@NotNull CheckedComponent component,
			@NotNull UpdateProvider provider,
			@NotNull UpdateSource source,
			boolean warn
	) {
		try {
			List<String> updates = provider.fetchRecentUpdates(source, BRANCH_UPDATE_LIMIT);
			int behind = countBehind(component.getVersion(), updates);
			if (behind == 0) {
				log.info("[Updater] You are using the latest dev build of {}.", component.getName());
				return;
			}

			if (warn) {
				log.warn("[Updater] You are {} commit{} behind the latest dev build of {}.",
						behind, behind == 1 ? "" : "s", component.getName());
			}

			publishAvailable(component, updates.getFirst(), behind);
		} catch (IOException ex) {
			log.debug("[Updater] Failed to check for new dev builds for {}. {}", component.getName(), ex.getMessage());
			eventPublisher.publishEvent(new UpdateCheckFailedEvent(component.getId(), ex));
		}
	}

	private static int countBehind(String version, List<String> updates) {
		String prefix = version.substring(version.lastIndexOf('-') + 1).toLowerCase();
		int behind = 0;
		for (String id : updates) {
			if (id.toLowerCase().startsWith(prefix)) break;
			behind++;
		}

		return behind;
	}

	private void publishAvailable(CheckedComponent component, String latestSha, int behind) {
		String version = component.getVersion();
		int lastDash = version.lastIndexOf('-');
		String branchLabel = lastDash > 0 ? version.substring(0, lastDash) : DEFAULT_BRANCH_LABEL;
		String shortSha = latestSha.length() > SHORT_SHA_LENGTH ? latestSha.substring(0, SHORT_SHA_LENGTH) : latestSha;

		eventPublisher.publishEvent(new UpdateAvailableEvent(
				component.getId(),
				component.getName(),
				version,
				branchLabel + "-" + shortSha,
				true,
				behind
		));
	}
}
