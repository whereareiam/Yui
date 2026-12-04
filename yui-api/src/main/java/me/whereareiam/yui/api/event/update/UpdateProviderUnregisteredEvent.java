package me.whereareiam.yui.api.event.update;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

/**
 * Event published when an update provider is unregistered.
 */
@Getter
@RequiredArgsConstructor
public class UpdateProviderUnregisteredEvent {
	private final @NotNull String providerId;
}
