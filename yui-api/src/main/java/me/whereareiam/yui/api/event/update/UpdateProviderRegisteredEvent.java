package me.whereareiam.yui.api.event.update;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

/**
 * Event published when an update provider is registered.
 */
@Getter
@RequiredArgsConstructor
public class UpdateProviderRegisteredEvent {
	private final @NotNull String providerId;
}
