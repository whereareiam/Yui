package me.whereareiam.yui.rooms.action;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import me.whereareiam.yui.api.action.ActionContext;
import me.whereareiam.yui.api.annotation.Action;
import me.whereareiam.yui.api.exception.ActionRefusedException;
import me.whereareiam.yui.api.message.Replies;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.rooms.message.GeneratedPanelMessages;
import me.whereareiam.yui.rooms.message.PanelMessages;
import me.whereareiam.yui.rooms.model.Preset;
import me.whereareiam.yui.rooms.model.RoomSettings;
import me.whereareiam.yui.rooms.panel.PresetPick;
import me.whereareiam.yui.rooms.panel.RoomPanel;
import me.whereareiam.yui.rooms.persistence.SetupStore;
import me.whereareiam.yui.rooms.room.Room;
import me.whereareiam.yui.rooms.room.RoomService;
import net.dv8tion.jda.api.components.label.Label;
import net.dv8tion.jda.api.components.textinput.TextInput;
import net.dv8tion.jda.api.components.textinput.TextInputStyle;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * {@code rooms:preset}, the presets menu of a room's panel, for its owner alone: loads a preset into the room, saves the
 * room's setup under the name its form asks for, up to the number {@code rooms.yml} allows, or shows the menu that
 * deletes one. The panel is kept again after its presets changed, so its menu lists them as they are.
 */
@Component
@RequiredArgsConstructor
public class PresetAction {
	static final String NAME = "name";
	private static final PanelMessages.Presets MESSAGES = new GeneratedPanelMessages().presets();

	private final @NotNull OwnedRoom owned;
	private final @NotNull RoomService rooms;
	private final @NotNull RoomPanel panel;
	private final @NotNull SetupStore setups;
	private final @NotNull Replies replies;
	private final @NotNull TextService texts;
	private final @NotNull ObjectProvider<RoomSettings> settings;

	@Action(RoomPanel.PRESET)
	public void preset(@NotNull ActionContext context, @NotNull Input input) {
		Room room = owned.of(context);
		if (input.getName() != null) {
			save(context, room, input.getName());
			return;
		}

		PresetPick pick = input.getPick();
		if (pick == null) return;

		switch (pick.getKind()) {
			case LOAD -> load(context, room, pick.named());
			case SAVE -> ask(context);
			case DELETE -> delete(context, room);
			case FORGET -> forget(context, room, pick.named());
		}
	}

	private void load(ActionContext context, Room room, String name) {
		Preset preset = setups.preset(room.owner(), name).orElseThrow(() -> new ActionRefusedException(MESSAGES.unknown(name)));
		rooms.apply(room, preset.getSetup());
		replies.success(context.getInteraction(), MESSAGES.loaded(preset.getName()));
	}

	// The form asks for the name; its run comes back to this action with it.
	private void ask(ActionContext context) {
		Fluctlight owner = context.getMember();
		TextInput name = TextInput.create(NAME, TextInputStyle.SHORT).setRequired(true).setMaxLength(Preset.NAME_LENGTH).build();
		context.openForm(texts.resolve(MESSAGES.saveTitle(), owner), List.of(Label.of(texts.resolve(MESSAGES.nameField(), owner), name)))
				.queue();
	}

	private void save(ActionContext context, Room room, String name) {
		int most = settings.getObject().getPresets();
		if (!setups.save(room.owner(), name, room.setup(), most)) throw new ActionRefusedException(MESSAGES.full(most));

		panel.keep(room);
		replies.success(context.getInteraction(), MESSAGES.saved(Preset.cleanName(name)));
	}

	private void delete(ActionContext context, Room room) {
		List<Preset> presets = setups.presets(room.owner());
		if (presets.isEmpty()) throw new ActionRefusedException(MESSAGES.none());

		panel.forgetting(context.getInteraction(), context.getMember(), presets);
	}

	private void forget(ActionContext context, Room room, String name) {
		setups.delete(room.owner(), name);
		panel.keep(room);
		replies.success(context.getInteraction(), MESSAGES.deleted(name));
	}

	/**
	 * What {@code rooms:preset} takes: what its menu picked, or, on the run its form sets off, the name to save under.
	 */
	@Value
	public static class Input {
		/**
		 * What the menu picked; null on the run the form sets off.
		 */
		@Nullable PresetPick pick;

		/**
		 * The name the form gave; null on the menu's run.
		 */
		@Nullable String name;

		@JsonCreator
		public Input(@JsonProperty("pick") @Nullable PresetPick pick, @JsonProperty("name") @Nullable String name) {
			this.pick = pick;
			this.name = name;
		}
	}
}
