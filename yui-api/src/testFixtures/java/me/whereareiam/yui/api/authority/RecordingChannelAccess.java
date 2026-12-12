package me.whereareiam.yui.api.authority;

import lombok.Value;
import me.whereareiam.yui.api.type.authority.AccessChange;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Yui's channel access without a server: each channel's latest keep is remembered with its path, entries and change,
 * every keep in order, and no member is ever checked.
 */
public final class RecordingChannelAccess implements ChannelAccess {
	private final Map<Long, Keep> kept = new HashMap<>();
	private final List<Keep> keeps = new ArrayList<>();

	@Override
	public synchronized void keep(long channel, @NotNull String path, @NotNull List<AccessEntry> entries, @NotNull AccessChange change) {
		Keep keep = new Keep(channel, path, List.copyOf(entries), change);
		kept.put(channel, keep);
		keeps.add(keep);
	}

	@Override
	public synchronized void release(long channel) {
		kept.remove(channel);
	}

	/**
	 * @param channel a channel, by id
	 * @return how it is kept now, empty when it is not
	 */
	public synchronized @NotNull Optional<Keep> of(long channel) {
		return Optional.ofNullable(kept.get(channel));
	}

	/**
	 * @return every keep so far, in order
	 */
	public synchronized @NotNull List<Keep> keeps() {
		return List.copyOf(keeps);
	}

	/**
	 * One call to {@link #keep(long, String, List, AccessChange)}.
	 */
	@Value
	public static class Keep {
		long channel;
		@NotNull String path;
		@NotNull List<AccessEntry> entries;
		@NotNull AccessChange change;
	}
}
