package me.whereareiam.yui.api.deadline;

import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;

import java.time.Instant;
import java.util.Optional;

/**
 * A plugin's {@link Deadlines}: every key and action it names without an id is qualified with the plugin's
 * ({@code onboarding:expire}), so plugins cannot take each other's deadlines.
 */
@RequiredArgsConstructor
public class PluginDeadlines implements Deadlines {
	private final @NotNull String pluginId;
	private final @NotNull Deadlines delegate;

	@Override
	public void set(@NotNull Deadline deadline) {
		delegate.set(new Deadline(qualify(deadline.getKey()), qualify(deadline.getAction()), deadline.getSubject(), deadline.getDueAt()));
	}

	@Override
	public boolean touch(@NotNull String key, @NotNull Instant dueAt) {
		return delegate.touch(qualify(key), dueAt);
	}

	@Override
	public boolean cancel(@NotNull String key) {
		return delegate.cancel(qualify(key));
	}

	@Override
	public @NotNull Optional<Deadline> find(@NotNull String key) {
		return delegate.find(qualify(key));
	}

	@NotNull String qualify(@NotNull String id) {
		return id.indexOf(':') >= 0 ? id : pluginId + ":" + id;
	}
}
