package me.whereareiam.yui.common.service.lifecycle;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.Registry;
import me.whereareiam.yui.api.Reloadable;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Everything {@code /yui reload} reloads: every {@link Reloadable} bean of Yui's context, and those of each running
 * plugin, which its part registers as it starts and removes as it stops. {@link #getAll()} gives them in the order
 * they reload, by {@link Reloadable.Stage}; within a stage Yui's own first, then the plugins' in the order they came.
 * Plugins come and go while a reload walks the result, so it is a copy.
 */
@Component
@RequiredArgsConstructor
public class ReloadableRegistry implements Registry<Reloadable> {
	private final @NotNull ObjectProvider<Reloadable> yui;
	private final Set<Reloadable> plugins = Collections.synchronizedSet(new LinkedHashSet<>());

	@Override
	public void register(@NotNull Reloadable reloadable) {
		plugins.add(reloadable);
	}

	@Override
	public void unregister(@NotNull Reloadable reloadable) {
		plugins.remove(reloadable);
	}

	@Override
	public @NotNull Collection<Reloadable> getAll() {
		Set<Reloadable> all = new LinkedHashSet<>();
		yui.orderedStream().forEach(all::add);
		synchronized (plugins) {
			all.addAll(plugins);
		}

		List<Reloadable> ordered = new ArrayList<>(all);
		ordered.sort(Comparator.comparing(Reloadable::stage));

		return List.copyOf(ordered);
	}
}
