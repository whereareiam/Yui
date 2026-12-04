package me.whereareiam.yui.api.event.update;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

/**
 * Event published when an update is available for a component.
 */
@Getter
@RequiredArgsConstructor
public class UpdateAvailableEvent {
	private final @NotNull String componentId;
	private final @NotNull String componentName;
	private final @NotNull String currentVersion;
	private final @NotNull String latestVersion;
	private final boolean devBuild;
}
