package me.whereareiam.yui.common.service.lifecycle;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.Reloadable;
import me.whereareiam.yui.installation.api.Reloads;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

/**
 * Reloads every {@link Reloadable} of Yui and its running plugins, in the order of their
 * {@link Reloadable.Stage}. One that fails is logged and the others still reload.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DefaultReloads implements Reloads {
	private final @NotNull ReloadableRegistry reloadables;

	@Override
	public void all() {
		log.info("Reloading components...");
		reloadables.getAll().forEach(this::reload);
		log.info("Reload completed.");
	}

	private void reload(Reloadable reloadable) {
		String name = reloadable.getClass().getSimpleName();
		try {
			reloadable.reload();
			log.debug("Reloaded {}", name);
		} catch (Exception failure) {
			log.error("Failed to reload {}", name, failure);
		}
	}
}
