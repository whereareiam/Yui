package me.whereareiam.yui.api.persistence.core;

import me.whereareiam.yui.api.model.PanelMessage;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The messages of panels, in memory: what Yui remembers of each panel's message, for tests of keeping panels without a
 * database.
 */
public final class InMemoryPanelPersistence implements PanelPersistence {
	private final Map<String, PanelMessage> rows = new ConcurrentHashMap<>();

	@Override
	public @NotNull Optional<PanelMessage> message(@NotNull String panel) {
		return Optional.ofNullable(rows.get(panel));
	}

	@Override
	public @NotNull Optional<PanelMessage> byMessage(long message) {
		return rows.values().stream().filter(row -> row.getMessage() == message).findFirst();
	}

	@Override
	public @NotNull List<PanelMessage> all() {
		return List.copyOf(rows.values());
	}

	@Override
	public void save(@NotNull PanelMessage message) {
		rows.put(message.getPanel(), message);
	}

	@Override
	public void forget(@NotNull String panel) {
		rows.remove(panel);
	}
}
