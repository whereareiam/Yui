package me.whereareiam.yui.api.authority;

import lombok.Value;
import me.whereareiam.yui.api.authority.type.AccessChange;
import me.whereareiam.yui.api.authority.type.AccessLevel;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Yui's channel access without a server: each channel's latest keep is remembered with its path, entries and change,
 * every keep in order, and no member is ever checked; a member of a kept channel has the level a test
 * {@link #grant grants} them.
 */
public final class RecordingChannelAccess implements ChannelAccess {
	private final Map<Long, Keep> kept = new HashMap<>();
	private final List<Keep> keeps = new ArrayList<>();
	private final Map<Long, Map<Long, AccessLevel>> levels = new HashMap<>();

	@Override
	public synchronized void keep(long channel, @NotNull String path, @NotNull List<AccessEntry> entries, @NotNull AccessChange change) {
		Keep keep = new Keep(channel, path, List.copyOf(entries), change);
		kept.put(channel, keep);
		keeps.add(keep);
	}

	@Override
	public synchronized @NotNull CompletableFuture<Optional<AccessLevel>> level(long channel, long member) {
		if (!kept.containsKey(channel)) return CompletableFuture.completedFuture(Optional.empty());

		return CompletableFuture.completedFuture(Optional.ofNullable(levels.getOrDefault(channel, Map.of()).get(member)));
	}

	@Override
	public synchronized @NotNull List<AccessEntry> entries(long channel) {
		return of(channel).map(Keep::getEntries).orElse(List.of());
	}

	@Override
	public synchronized void release(long channel) {
		kept.remove(channel);
	}

	/**
	 * Gives a member a level on a channel, as if its entries let them in so, for as long as the channel is kept.
	 *
	 * @param channel the channel, by id
	 * @param member  the member, by user id
	 * @param level   the level
	 */
	public synchronized void grant(long channel, long member, @NotNull AccessLevel level) {
		levels.computeIfAbsent(channel, ignored -> new HashMap<>()).put(member, level);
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
