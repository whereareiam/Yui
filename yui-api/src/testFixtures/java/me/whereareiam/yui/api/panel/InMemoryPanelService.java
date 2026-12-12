package me.whereareiam.yui.api.panel;

import lombok.Getter;
import me.whereareiam.yui.api.model.Fluctlight;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Keeps panels in memory and posts nothing: the panels kept now by id, the ids redrawn and the panels shown in replies,
 * for tests of code that keeps panels, or a context that only has to find a {@link PanelService}.
 */
@Getter
public final class InMemoryPanelService implements PanelService {
	private final Map<String, Panel> kept = new LinkedHashMap<>();
	private final List<String> redrawn = new ArrayList<>();
	private final List<Panel> replies = new ArrayList<>();

	@Override
	public void keep(@NotNull Panel panel) {
		kept.put(panel.getId(), panel);
	}

	@Override
	public void redraw(@NotNull String id) {
		if (kept.containsKey(id)) redrawn.add(id);
	}

	@Override
	public void drop(@NotNull String id) {
		kept.remove(id);
	}

	@Override
	public void reply(@NotNull IReplyCallback interaction, @NotNull Fluctlight member, @NotNull Panel panel) {
		replies.add(panel);
	}

	@Override
	public @NotNull Collection<Panel> panels() {
		return List.copyOf(kept.values());
	}
}
