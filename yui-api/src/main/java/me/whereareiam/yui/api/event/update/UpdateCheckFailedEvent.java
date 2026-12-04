package me.whereareiam.yui.api.event.update;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

/**
 * Event published when an update check fails.
 */
@Getter
@RequiredArgsConstructor
public class UpdateCheckFailedEvent {
	private final @NotNull String componentId;
	private final @NotNull Throwable cause;
}
