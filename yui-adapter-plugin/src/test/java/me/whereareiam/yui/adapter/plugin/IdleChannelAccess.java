package me.whereareiam.yui.adapter.plugin;

import me.whereareiam.yui.api.authority.AccessEntry;
import me.whereareiam.yui.api.authority.ChannelAccess;
import me.whereareiam.yui.api.type.authority.AccessChange;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Yui's channel access without a server: the entries each channel is kept with are remembered, and no member is ever
 * checked. Stands in for Yui's own service, which needs Discord, where a plugin's context only has to find one beneath
 * it.
 */
final class IdleChannelAccess implements ChannelAccess {
	private final Map<Long, List<AccessEntry>> kept = new HashMap<>();

	@Override
	public void keep(long channel, @NotNull String path, @NotNull List<AccessEntry> entries, @NotNull AccessChange change) {
		kept.put(channel, List.copyOf(entries));
	}

	@Override
	public void release(long channel) {
		kept.remove(channel);
	}
}
