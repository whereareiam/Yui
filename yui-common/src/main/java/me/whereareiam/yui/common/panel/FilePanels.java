package me.whereareiam.yui.common.panel;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.Reloadable;
import me.whereareiam.yui.api.action.ActionButton;
import me.whereareiam.yui.api.action.ActionControl;
import me.whereareiam.yui.api.atlas.Atlas;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.model.PanelMessage;
import me.whereareiam.yui.api.panel.Panel;
import me.whereareiam.yui.api.panel.PanelTexts;
import me.whereareiam.yui.api.persistence.core.PanelPersistence;
import me.whereareiam.yui.common.panel.config.PanelSettings;
import me.whereareiam.yui.common.panel.config.PanelsProvider;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/**
 * The panels of the files in {@code panels/}: kept when Yui starts and taken again on every {@code /yui reload}. A
 * panel taken out of the files has its message deleted. Their ids are their names; a plugin's panels are qualified with
 * its id, so they are never mistaken for a panel taken out of the files. A panel's problems, such as a button that
 * names no action, are named by its file and its name.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FilePanels implements Reloadable {
	private final @NotNull PanelsProvider files;
	private final @NotNull DefaultPanelService panels;
	private final @NotNull PanelPersistence persistence;
	private final @NotNull Atlas atlas;
	private final @NotNull Embeds embeds;

	@Override
	public void reload() {
		sync();
	}

	/**
	 * Keeps every panel of the files, and drops the ones taken out of them.
	 *
	 * @throws IllegalArgumentException when a panel's {@code style} has a fault, naming each; the panels stay as they are
	 */
	public void sync() {
		checkStyles();
		Set<String> names = new HashSet<>();
		files.get().getFiles().forEach((path, filePanels) -> filePanels.forEach((name, settings) -> {
			names.add(name);
			panels.keep(panel(path, name, settings), "panels/" + path + ": " + name, "buttons");
		}));

		Stream.concat(persistence.all().stream().map(PanelMessage::getPanel), panels.panels().stream().map(Panel::getId))
				.filter(id -> id.indexOf(':') < 0 && !names.contains(id))
				.distinct()
				.toList()
				.forEach(panels::drop);
		log.info("[Panels] Keeping {} panels of panels/", names.size());
	}

	private void checkStyles() {
		List<String> faults = new ArrayList<>();
		files.get().getFiles().forEach((path, filePanels) -> filePanels.forEach((name, settings) ->
				embeds.faults(settings.getStyle(), value -> false)
						.forEach(fault -> faults.add("panels/" + path + ": " + name + ": style: " + fault))));

		if (!faults.isEmpty()) throw new IllegalArgumentException(String.join("; ", faults));
	}

	private Panel panel(String path, String name, PanelSettings settings) {
		String texts = "panels." + path.replace('/', '.') + "." + name;
		List<ActionControl> buttons = new ArrayList<>();
		List<PanelSettings.ButtonSettings> actions = settings.getButtons();
		for (int index = 0; index < actions.size(); index++) {
			PanelSettings.ButtonSettings button = actions.get(index);
			buttons.add(ActionButton.builder()
					.action(button.getAction())
					.with(button.getWith())
					.requires(button.getRequires())
					.style(button.getStyle())
					.label(Message.of(texts + ".buttons." + index))
					.build());
		}

		return Panel.builder()
				.id(name)
				.channel(atlas.id(settings.getChannel()))
				.placement(placement(settings))
				.content(PanelTexts.builder()
						.title(Message.of(texts + ".title"))
						.description(Message.of(texts + ".description"))
						.image(Message.of(texts + ".image"))
						.style(settings.getStyle())
						.translate(settings.isTranslate())
						.build())
				.controls(buttons)
				.build();
	}

	private static Panel.Placement placement(PanelSettings settings) {
		return switch (settings.getKind()) {
			case KEPT -> Panel.Placement.kept();
			case PINNED -> Panel.Placement.pinned();
			case NEWEST -> Panel.Placement.newest(settings.getNewest().getAfter(), settings.getNewest().getQuiet());
		};
	}
}
