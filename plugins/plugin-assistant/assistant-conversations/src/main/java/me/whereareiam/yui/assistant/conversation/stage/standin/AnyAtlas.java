package me.whereareiam.yui.assistant.conversation.stage.standin;

import me.whereareiam.yui.api.atlas.Atlas;
import me.whereareiam.yui.api.atlas.AtlasKind;
import me.whereareiam.yui.api.atlas.AtlasRef;
import me.whereareiam.yui.api.atlas.MappedAtlas;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * An Atlas in which every name stands for something, an id of its own given when it is first named: a conversation needs no
 * server, only that its channel is the one an agent names.
 */
public final class AnyAtlas implements Atlas {
	private final Map<String, Long> ids = new ConcurrentHashMap<>();
	private final AtomicLong next = new AtomicLong(1000);

	@Override
	public @NotNull Set<Long> ids(@NotNull AtlasRef ref) {
		return ids(ref.kind(), ref.getText());
	}

	@Override
	public long id(@NotNull AtlasRef ref) {
		return ids(ref).iterator().next();
	}

	@Override
	public @NotNull Set<Long> ids(@NotNull AtlasKind kind, @NotNull String text) {
		if (!text.isEmpty() && text.chars().allMatch(Character::isDigit)) return Set.of(Long.parseLong(text));

		return Set.of(ids.computeIfAbsent(kind.singular() + ":" + text, name -> next.incrementAndGet()));
	}

	@Override
	public @NotNull Map<String, Set<Long>> names(@NotNull AtlasKind kind) {
		return Map.of();
	}

	@Override
	public @NotNull List<AtlasKind> kinds() {
		return MappedAtlas.empty().kinds();
	}

	@Override
	public @NotNull Optional<AtlasKind> kind(@NotNull String key) {
		return MappedAtlas.empty().kind(key);
	}
}
