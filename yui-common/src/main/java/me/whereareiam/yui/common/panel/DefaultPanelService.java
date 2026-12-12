package me.whereareiam.yui.common.panel;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.action.ActionBinding;
import me.whereareiam.yui.api.action.ActionButton;
import me.whereareiam.yui.api.action.ActionControl;
import me.whereareiam.yui.api.action.ActionService;
import me.whereareiam.yui.api.component.ButtonGrid;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.model.PanelMessage;
import me.whereareiam.yui.api.panel.Panel;
import me.whereareiam.yui.api.panel.PanelService;
import me.whereareiam.yui.api.panel.PanelTexts;
import me.whereareiam.yui.api.persistence.core.PanelPersistence;
import me.whereareiam.yui.common.panel.draw.PanelRenderer;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Yui's {@link PanelService}: holds the panels kept while Yui runs, with their controls bound to their actions, and
 * hands each change to {@link PanelPublisher} once its controls were checked; panels shown in replies go to
 * {@link PanelViews}. Panels are held by id, so plugins may keep them by the hundred.
 */
@Service
@RequiredArgsConstructor
public class DefaultPanelService implements PanelService {
	/**
	 * The name of Yui's own action that shows a panel's texts to a member in their language.
	 */
	public static final String TRANSLATE = "translate";

	private final Map<String, KeptPanel> kept = new ConcurrentHashMap<>();

	private final @NotNull PanelPublisher publisher;
	private final @NotNull ActionService actions;
	private final @NotNull PanelPersistence persistence;
	private final @NotNull PanelViews views;

	@Override
	public void keep(@NotNull Panel panel) {
		keep(panel, "the panel " + panel.getId(), "controls");
	}

	/**
	 * Keeps a panel, naming its problems by where it is written.
	 *
	 * @param panel    the panel
	 * @param place    where it is written, such as {@code panels/server: rules}
	 * @param controls the name of its list of controls there, such as {@code buttons}
	 * @throws IllegalArgumentException when its controls take more rows than a message holds, or a control does not hold
	 */
	public void keep(@NotNull Panel panel, @NotNull String place, @NotNull String controls) {
		List<ActionControl> shown = controls(panel);
		fits(shown, place + "." + controls);

		KeptPanel now = new KeptPanel(panel, bind(shown, place + "." + controls));
		KeptPanel before = kept.put(panel.getId(), now);
		if (before != null) before.close();

		publishOnceChecked(now);
	}

	@Override
	public void redraw(@NotNull String id) {
		KeptPanel panel = kept.get(id);
		if (panel != null) publishOnceChecked(panel);
	}

	@Override
	public void drop(@NotNull String id) {
		KeptPanel dropped = kept.remove(id);
		if (dropped != null) dropped.close();
		publisher.delete(id);
	}

	@Override
	public void reply(@NotNull IReplyCallback interaction, @NotNull Fluctlight member, @NotNull Panel panel) {
		String place = "the reply panel " + panel.getId() + ".controls";
		fits(panel.getControls(), place);
		views.show(interaction, member, new KeptPanel(panel, bind(panel.getControls(), place)));
	}

	@Override
	public @NotNull Collection<Panel> panels() {
		return kept.values().stream().map(KeptPanel::getPanel).toList();
	}

	/**
	 * Lets go of the panels of a stopping plugin: their messages stay as they are until it keeps them again.
	 *
	 * @param owner the plugin's id
	 */
	public void release(@NotNull String owner) {
		kept.entrySet().removeIf(entry -> {
			boolean owned = entry.getKey().startsWith(owner + ":");
			if (owned) entry.getValue().close();

			return owned;
		});
	}

	/**
	 * @return the panels kept now, with their controls
	 */
	public @NotNull Collection<KeptPanel> kept() {
		return List.copyOf(kept.values());
	}

	/**
	 * @param message a message, by id
	 * @return the panel kept in it, such as the one a used control is under
	 */
	public @NotNull Optional<KeptPanel> byMessage(long message) {
		return persistence.byMessage(message).map(PanelMessage::getPanel).map(kept::get);
	}

	/**
	 * @param message the message a used control is under, by id
	 * @param key     the control's key: its place among a kept panel's controls, or a reply's key and the place
	 * @return its binding, empty for a control of a panel no longer kept or shown, or one the panel no longer has
	 */
	public @NotNull Optional<ActionBinding> control(long message, @Nullable String key) {
		if (key == null) return Optional.empty();
		if (key.contains(PanelRenderer.VIEW)) return views.control(key);

		return byMessage(message).flatMap(panel -> panel.control(key));
	}

	private static void fits(List<ActionControl> controls, String place) {
		if (PanelRenderer.rows(controls) > Panel.MAX_ROWS)
			throw new IllegalArgumentException(place + ": a message holds at most " + Panel.MAX_ROWS + " rows of " + ButtonGrid.ROW
					+ " buttons, a menu taking a row of its own, the translate button among them");
	}

	private void publishOnceChecked(KeptPanel panel) {
		panel.checked().thenRun(() -> {
			if (kept.get(panel.getPanel().getId()) == panel) publisher.publish(panel);
		});
	}

	// Its controls, and the translate button last when its texts carry one.
	private static List<ActionControl> controls(Panel panel) {
		List<ActionControl> controls = new ArrayList<>(panel.getControls());
		if (panel.getContent() instanceof PanelTexts texts && texts.isTranslate())
			controls.add(ActionButton.builder().action(TRANSLATE).build());

		return controls;
	}

	// Every control bound, or none: one that does not hold lets go of those bound before it.
	private List<ActionBinding> bind(List<ActionControl> controls, String place) {
		List<ActionBinding> bound = new ArrayList<>();
		try {
			for (int index = 0; index < controls.size(); index++)
				bound.add(actions.bind(place + "[" + index + "]", controls.get(index)));
		} catch (IllegalArgumentException problem) {
			bound.forEach(ActionBinding::close);
			throw problem;
		}

		return List.copyOf(bound);
	}
}
