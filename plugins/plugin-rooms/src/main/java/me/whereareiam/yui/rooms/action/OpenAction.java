package me.whereareiam.yui.rooms.action;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import me.whereareiam.yui.api.action.ActionContext;
import me.whereareiam.yui.api.annotation.Action;
import me.whereareiam.yui.api.exception.ActionRefusedException;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.rooms.message.GeneratedPanelMessages;
import me.whereareiam.yui.rooms.message.GeneratedRoomMessages;
import me.whereareiam.yui.rooms.model.Preset;
import me.whereareiam.yui.rooms.model.Setup;
import me.whereareiam.yui.rooms.panel.RoomOffer;
import me.whereareiam.yui.rooms.panel.RoomPanel;
import me.whereareiam.yui.rooms.persistence.SetupStore;
import me.whereareiam.yui.rooms.room.Room;
import me.whereareiam.yui.rooms.room.RoomOpening;
import me.whereareiam.yui.rooms.room.RoomRegistry;
import net.dv8tion.jda.api.entities.Member;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * {@code rooms:open}, an action for buttons such as one under a panel of {@code panels/}: shows the member their room's
 * panel when they have one, as {@code /room} does, and otherwise opens their room, from the preset its input names or
 * from their last setup.
 */
@Component
@RequiredArgsConstructor
public class OpenAction {
	private final @NotNull RoomRegistry registry;
	private final @NotNull RoomOpening opening;
	private final @NotNull RoomOffer offer;
	private final @NotNull RoomPanel panel;
	private final @NotNull SetupStore setups;

	@Action(RoomOffer.OPEN)
	public void open(@NotNull ActionContext context, @NotNull Input input) {
		Fluctlight user = context.getMember();
		Optional<Room> owned = registry.ownedBy(user.getId());
		if (owned.isPresent()) {
			panel.reply(context.getInteraction(), user, owned.get());
			return;
		}

		Member member = context.getInteraction().getMember();
		if (member == null) throw new ActionRefusedException(new GeneratedRoomMessages().problems().notOpened());

		offer.open(context.getInteraction(), user, member, setup(user.getId(), input.getPreset()));
	}

	private Setup setup(long member, @Nullable String preset) {
		if (preset == null) return opening.start(member);

		return setups.preset(member, preset).map(Preset::getSetup).orElseThrow(() ->
				new ActionRefusedException(new GeneratedPanelMessages().presets().unknown(Preset.cleanName(preset))));
	}

	/**
	 * What {@code rooms:open} takes: a preset to open the room with, its menu's choice; none for the last setup.
	 */
	@Value
	public static class Input {
		/**
		 * The preset's name; null for the last setup.
		 */
		@Nullable String preset;

		@JsonCreator
		public Input(@JsonProperty("preset") @Nullable String preset) {
			this.preset = preset;
		}
	}
}
