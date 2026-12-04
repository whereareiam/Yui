package me.whereareiam.yui.api.event.update;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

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
	private final @Nullable Integer commitsBehind;

	public UpdateAvailableEvent(
			@NotNull String componentId,
			@NotNull String componentName,
			@NotNull String currentVersion,
			@NotNull String latestVersion,
			boolean devBuild
	) {
		this(componentId, componentName, currentVersion, latestVersion, devBuild, null);
	}
}
