package me.whereareiam.yui.api.panel;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.model.Fluctlight;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;

/**
 * A plugin's {@link PanelService}: every id it names is qualified with the plugin's id ({@code rooms:room-123}), so
 * plugins never take each other's panels or those of {@code panels/}, and Yui knows whose panels to let go when the
 * plugin stops.
 *
 * <pre>{@code
 * PanelService panels = new PluginPanelService("rooms", yui);
 * panels.drop("room-123"); // drops rooms:room-123
 * }</pre>
 */
@RequiredArgsConstructor
public class PluginPanelService implements PanelService {
	private final @NotNull String pluginId;
	private final @NotNull PanelService delegate;

	@Override
	public void keep(@NotNull Panel panel) {
		delegate.keep(panel.toBuilder().id(qualify(panel.getId())).build());
	}

	@Override
	public void redraw(@NotNull String id) {
		delegate.redraw(qualify(id));
	}

	@Override
	public void drop(@NotNull String id) {
		delegate.drop(qualify(id));
	}

	@Override
	public void reply(@NotNull IReplyCallback interaction, @NotNull Fluctlight member, @NotNull Panel panel) {
		delegate.reply(interaction, member, panel.toBuilder().id(qualify(panel.getId())).build());
	}

	@Override
	public @NotNull Collection<Panel> panels() {
		return delegate.panels().stream().filter(panel -> panel.getId().startsWith(pluginId + ":")).toList();
	}

	private String qualify(String id) {
		return id.startsWith(pluginId + ":") ? id : pluginId + ":" + id;
	}
}
