package me.whereareiam.yui.api.event.update;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

/**
 * Event published when a component is running a local dev build.
 */
@Getter
@RequiredArgsConstructor
public class UpdateLocalNotificationEvent {
	private final @NotNull String componentId;
	private final @NotNull String componentName;
	private final @NotNull String currentVersion;
}
