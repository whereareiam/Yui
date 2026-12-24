package me.whereareiam.yui.api.authority;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.authority.type.AccessChange;
import me.whereareiam.yui.api.authority.type.AccessLevel;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * A plugin's {@link ChannelAccess}: every path it names is qualified with the plugin's id ({@code rooms:rooms.123.access}),
 * so Yui knows whose channels to let go when the plugin stops.
 */
@RequiredArgsConstructor
public class PluginChannelAccess implements ChannelAccess {
	private final @NotNull String pluginId;
	private final @NotNull ChannelAccess delegate;

	@Override
	public void keep(long channel, @NotNull String path, @NotNull List<AccessEntry> entries, @NotNull AccessChange change) {
		delegate.keep(channel, path.startsWith(pluginId + ":") ? path : pluginId + ":" + path, entries, change);
	}

	@Override
	public @NotNull CompletableFuture<Optional<AccessLevel>> level(long channel, long member) {
		return delegate.level(channel, member);
	}

	@Override
	public @NotNull List<AccessEntry> entries(long channel) {
		return delegate.entries(channel);
	}

	@Override
	public void release(long channel) {
		delegate.release(channel);
	}
}
