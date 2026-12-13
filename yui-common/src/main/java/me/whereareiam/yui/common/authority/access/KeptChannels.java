package me.whereareiam.yui.common.authority.access;

import lombok.RequiredArgsConstructor;
import lombok.Value;
import me.whereareiam.conditia.Conditions;
import me.whereareiam.conditia.DeferredPlace;
import me.whereareiam.conditia.exception.ConditionException;
import me.whereareiam.yui.api.authority.AccessEntry;
import me.whereareiam.yui.api.permission.PermissionParts;
import me.whereareiam.yui.common.authority.access.plan.Overwrite;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * The channels Yui keeps, each with its entries bound like any {@code requires:} list, for the member only: a condition
 * about an interaction fits no part here, so it fails to bind.
 */
@Component
@RequiredArgsConstructor
class KeptChannels {
	private final Map<Long, Kept> kept = new ConcurrentHashMap<>();
	private final @NotNull Conditions conditions;

	/**
	 * Keeps a channel with the entries, in place of the ones before.
	 *
	 * @throws ConditionException when an entry names an unknown condition or one about an interaction
	 */
	void keep(long channel, @NotNull String path, @NotNull List<AccessEntry> entries) {
		List<DeferredPlace> places = new ArrayList<>();
		try {
			for (int index = 0; index < entries.size(); index++) {
				String entryPath = path + "[" + index + "].requires";
				places.add(conditions.deferredPlace(entryPath, entries.get(index).getRequires(), PermissionParts.ACTOR));
			}
		} catch (ConditionException exception) {
			places.forEach(DeferredPlace::close);
			throw exception;
		}

		Kept before = kept.put(channel, new Kept(path, List.copyOf(entries), List.copyOf(places)));
		if (before != null) before.close();
	}

	/**
	 * @return whether the channel was kept
	 */
	boolean release(long channel) {
		Kept before = kept.remove(channel);
		if (before != null) before.close();

		return before != null;
	}

	/**
	 * @param owner a plugin's id, {@code yui} for the channels of Yui's own conversations, or {@code null} for the
	 *              channels of {@code channels/}
	 * @return the channels the owner keeps
	 */
	@NotNull Set<Long> of(@Nullable String owner) {
		return kept.entrySet().stream()
				.filter(entry -> Objects.equals(entry.getValue().owner(), owner))
				.map(Map.Entry::getKey)
				.collect(Collectors.toSet());
	}

	/**
	 * @return every kept channel
	 */
	@NotNull Set<Long> all() {
		return Set.copyOf(kept.keySet());
	}

	/**
	 * @return the channel as it is kept, empty when it is not
	 */
	@NotNull Optional<Kept> get(long channel) {
		return Optional.ofNullable(kept.get(channel));
	}

	/**
	 * A kept channel: where its entries come from, the entries, and their bound requirements.
	 */
	@Value
	static class Kept {
		@NotNull String path;
		@NotNull List<AccessEntry> entries;
		@NotNull List<DeferredPlace> places;

		// A plugin's paths start with its id and a colon, Yui's own besides channels/ with "yui:"; those of channels/ have none.
		@Nullable String owner() {
			int colon = path.indexOf(':');
			return colon < 0 ? null : path.substring(0, colon);
		}

		// The @everyone overwrite of the entries for everyone; empty when none is.
		@NotNull Optional<Overwrite> everyone() {
			return Overwrite.of(entries.stream().filter(AccessEntry::isForEveryone).toList());
		}

		void close() {
			places.forEach(DeferredPlace::close);
		}
	}
}
