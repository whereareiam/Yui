package me.whereareiam.yui.rooms.panel;

import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.action.ActionButton;
import me.whereareiam.yui.api.action.ActionControl;
import me.whereareiam.yui.api.action.ActionMenu;
import me.whereareiam.yui.api.action.ActionPicker;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.panel.Panel;
import me.whereareiam.yui.api.panel.PanelDrawing;
import me.whereareiam.yui.api.panel.PanelService;
import me.whereareiam.yui.rooms.Rooms;
import me.whereareiam.yui.rooms.message.GeneratedPanelMessages;
import me.whereareiam.yui.rooms.message.PanelMessages;
import me.whereareiam.yui.rooms.model.Preset;
import me.whereareiam.yui.rooms.model.RoomSettings;
import me.whereareiam.yui.rooms.persistence.SetupStore;
import me.whereareiam.yui.rooms.room.Room;
import me.whereareiam.yui.rooms.room.RoomRegistry;
import net.dv8tion.jda.api.components.selections.EntitySelectMenu;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * A room's panel, which Yui keeps pinned in the room's chat: the room's setup, drawn each time from the room as it is,
 * and controls that set off Rooms' actions: Settings and the lock, pickers that invite, kick and hand the room over,
 * and the owner's presets. Each action lets only the room's owner use it. The panel is kept again when its controls
 * change, drawn again when only what it shows does, and dropped when the room closes.
 */
@Component
@RequiredArgsConstructor
public class RoomPanel {
	public static final String SETTINGS = "settings";
	public static final String LOCK = "lock";
	public static final String INVITE = "invite";
	public static final String KICK = "kick";
	public static final String HAND_OVER = "hand-over";
	public static final String PRESET = "preset";

	/**
	 * The input of {@link #INVITE} and {@link #KICK}, the members picked.
	 */
	public static final String MEMBERS = "members";

	/**
	 * The input of {@link #HAND_OVER}, the member picked.
	 */
	public static final String MEMBER = "member";

	/**
	 * The input of {@link #PRESET}, what was picked of the presets menu.
	 */
	public static final String PICK = "pick";

	/**
	 * The most members picked at once to invite or kick.
	 */
	private static final int PICKED = 10;
	private static final PanelMessages MESSAGES = new GeneratedPanelMessages();

	private final @NotNull PanelService panels;
	private final @NotNull RoomRegistry registry;
	private final @NotNull RoomView view;
	private final @NotNull SetupStore setups;
	private final @NotNull ObjectProvider<RoomSettings> settings;

	/**
	 * Keeps a room's panel with its controls as they are now, such as once it opened or its lock or presets changed.
	 *
	 * @param room the room
	 */
	public void keep(@NotNull Room room) {
		panels.keep(panel(room));
	}

	/**
	 * Draws a room's panel again, after what it shows changed.
	 *
	 * @param room the room
	 */
	public void redraw(@NotNull Room room) {
		panels.redraw(id(room.channel()));
	}

	/**
	 * Stops keeping a closed room's panel.
	 *
	 * @param channel the room's channel, by id
	 */
	public void drop(long channel) {
		panels.drop(id(channel));
	}

	/**
	 * Shows a room's panel to its owner in a reply, such as for {@code /room}.
	 *
	 * @param interaction what is answered, not answered yet
	 * @param member      who sees it
	 * @param room        the room
	 */
	public void reply(@NotNull IReplyCallback interaction, @NotNull Fluctlight member, @NotNull Room room) {
		panels.reply(interaction, member, panel(room));
	}

	/**
	 * Shows an owner the menu that deletes one of their presets, in a reply.
	 *
	 * @param interaction what is answered, not answered yet
	 * @param owner       the owner
	 * @param presets     their presets
	 */
	public void forgetting(@NotNull IReplyCallback interaction, @NotNull Fluctlight owner, @NotNull List<Preset> presets) {
		PanelMessages.Presets words = MESSAGES.presets();
		ActionMenu.ActionMenuBuilder menu = ActionMenu.builder().action(action(PRESET)).input(PICK).label(words.deletePicker());
		presets.stream().limit(ActionMenu.MAX_OPTIONS).forEach(preset -> menu.option(option(PresetPick.forget(preset.getName()),
				words.deleteOne(preset.getName()))));

		panels.reply(interaction, owner, Panel.builder()
				.id("presets-" + owner.getId())
				.content((PanelDrawing) () -> List.of(view.deleting(owner)))
				.control(menu.build())
				.build());
	}

	/**
	 * @param name one of Rooms' actions
	 * @return its full name
	 */
	public static @NotNull String action(@NotNull String name) {
		return Rooms.ID + ":" + name;
	}

	private Panel panel(Room room) {
		long channel = room.channel();
		PanelDrawing drawing = () -> registry.at(channel).map(view::panel).map(List::of).orElseGet(List::of);

		return Panel.builder()
				.id(id(channel))
				.channel(channel)
				.placement(Panel.Placement.pinned())
				.content(drawing)
				.controls(controls(room))
				.build();
	}

	private List<ActionControl> controls(Room room) {
		List<ActionControl> controls = new ArrayList<>();
		controls.add(ActionButton.builder().action(action(SETTINGS)).build());
		controls.add(ActionButton.builder().action(action(LOCK)).label(room.getKept().isLocked() ? MESSAGES.unlock() : null).build());

		controls.add(picker(INVITE, MEMBERS, PICKED));
		controls.add(picker(KICK, MEMBERS, PICKED));
		controls.add(picker(HAND_OVER, MEMBER, 1));
		if (settings.getObject().getPresets() > 0) controls.add(presets(setups.presets(room.owner())));

		return controls;
	}

	private static ActionPicker picker(String name, String input, int most) {
		return ActionPicker.builder()
				.action(action(name))
				.input(input)
				.target(EntitySelectMenu.SelectTarget.USER)
				.max(most)
				.build();
	}

	private static ActionMenu presets(List<Preset> presets) {
		PanelMessages.Presets words = MESSAGES.presets();
		ActionMenu.ActionMenuBuilder menu = ActionMenu.builder().action(action(PRESET)).input(PICK);
		presets.stream().limit(RoomSettings.PRESETS_MOST)
				.forEach(preset -> menu.option(option(PresetPick.load(preset.getName()), words.load(preset.getName()))));
		menu.option(option(PresetPick.save(), words.save()));
		if (!presets.isEmpty()) menu.option(option(PresetPick.delete(), words.delete()));

		return menu.build();
	}

	private static ActionMenu.Option option(PresetPick pick, Message label) {
		return new ActionMenu.Option(pick.value(), label);
	}

	private static String id(long channel) {
		return "room-" + channel;
	}
}
