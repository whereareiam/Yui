package me.whereareiam.yui.common.update;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.update.UpdateProvider;
import me.whereareiam.yui.api.update.UpdateService;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.Optional;

/**
 * Default implementation of the UpdateService.
 */
@Service
@RequiredArgsConstructor
public class DefaultUpdateService implements UpdateService {
	private final @NotNull UpdateProviderRegistry registry;
	private final @NotNull UpdateScheduler scheduler;

	@Override
	public void registerProvider(@NotNull UpdateProvider provider) {
		registry.register(provider);
	}

	@Override
	public boolean unregisterProvider(@NotNull String providerId) {
		return registry.unregister(providerId);
	}

	@Override
	public Optional<UpdateProvider> getProvider(@NotNull String providerId) {
		return registry.get(providerId);
	}

	@Override
	public Collection<UpdateProvider> getProviders() {
		return registry.all();
	}

	@Override
	public void checkUpdates() {
		scheduler.checkCoreUpdates();
	}

	@Override
	public void checkPluginUpdates(@NotNull String pluginId) {
		scheduler.checkPluginUpdates(pluginId);
	}

	@Override
	public void checkAllPluginUpdates() {
		scheduler.checkAllPluginUpdates();
	}
}
