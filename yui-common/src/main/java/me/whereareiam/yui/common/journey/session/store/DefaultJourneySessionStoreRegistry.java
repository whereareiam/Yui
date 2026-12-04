package me.whereareiam.yui.common.journey.session.store;

import me.whereareiam.yui.api.journey.session.store.JourneySessionStore;
import me.whereareiam.yui.api.journey.session.store.JourneySessionStoreRegistry;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The journey session stores by id: every store bean of Yui's context at start, and those plugins register later. A
 * session without a store of its own is kept in memory.
 */
@Component
public class DefaultJourneySessionStoreRegistry implements JourneySessionStoreRegistry {
	private final @NotNull Map<String, JourneySessionStore> stores = new ConcurrentHashMap<>();

	public DefaultJourneySessionStoreRegistry(@NotNull ObjectProvider<JourneySessionStore> storeProvider) {
		storeProvider.orderedStream().forEach(this::register);
	}

	@Override
	public void register(@NotNull JourneySessionStore store) {
		if (store.getId().isBlank()) throw new IllegalArgumentException("JourneySessionStore id cannot be null or blank");

		stores.put(store.getId(), store);
	}

	@Override
	public @NotNull Optional<JourneySessionStore> get(@Nullable String id) {
		if (id == null || id.isBlank()) return Optional.empty();

		return Optional.ofNullable(stores.get(id));
	}

	@Override
	public @NotNull JourneySessionStore resolve(@Nullable String id) {
		String effectiveId = (id == null || id.isBlank()) ? "in-memory" : id;
		JourneySessionStore store = stores.get(effectiveId);
		if (store == null) throw new IllegalStateException("Journey session session not found: " + effectiveId);

		return store;
	}

	@Override
	public @NotNull Collection<JourneySessionStore> all() {
		return stores.values();
	}
}
