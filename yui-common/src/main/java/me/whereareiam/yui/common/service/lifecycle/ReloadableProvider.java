package me.whereareiam.yui.common.service.lifecycle;

import me.whereareiam.yui.api.Registry;
import me.whereareiam.yui.api.Reloadable;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The registry of everything {@code /reload} reloads: Yui's configuration providers and services, and the plugins'
 * own, in the order they registered. Plugins register and unregister while a reload walks the registry, so a
 * reload walks a copy.
 */
@Component
public class ReloadableProvider implements Registry<Reloadable> {
	private final Set<Reloadable> reloadables = Collections.synchronizedSet(new LinkedHashSet<>());

	@Override
	public void register(Reloadable reloadable) {
		reloadables.add(reloadable);
	}

	@Override
	public void unregister(Reloadable reloadable) {
		reloadables.remove(reloadable);
	}

	@Override
	public Collection<Reloadable> getAll() {
		synchronized (reloadables) {
			return List.copyOf(reloadables);
		}
	}
}
