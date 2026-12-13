package me.whereareiam.yui.rooms.command;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.annotation.command.Argument;
import me.whereareiam.yui.api.annotation.command.Command;
import me.whereareiam.yui.api.annotation.command.Definition;
import me.whereareiam.yui.api.annotation.command.Optional;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.message.Replies;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.rooms.message.GeneratedPanelMessages;
import me.whereareiam.yui.rooms.message.PanelMessages;
import me.whereareiam.yui.rooms.model.Preset;
import me.whereareiam.yui.rooms.panel.RoomOffer;
import me.whereareiam.yui.rooms.panel.RoomPanel;
import me.whereareiam.yui.rooms.persistence.SetupStore;
import me.whereareiam.yui.rooms.room.Room;
import me.whereareiam.yui.rooms.room.RoomRegistry;
import me.whereareiam.yui.rooms.room.RoomService;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

/**
 * {@code /room [preset]}: shows the member their room's panel, or, when they have none, offers to open one
 * ({@link RoomOffer}). With a preset it opens their room with it, or loads it into the room they have.
 */
@Component
@RequiredArgsConstructor
public class RoomCommand {
	private static final PanelMessages.Presets PRESETS = new GeneratedPanelMessages().presets();

	private final @NotNull RoomRegistry registry;
	private final @NotNull RoomService rooms;
	private final @NotNull RoomPanel panel;
	private final @NotNull RoomOffer offer;
	private final @NotNull SetupStore setups;
	private final @NotNull Replies replies;

	@Definition("room")
	@Command("room [preset]")
	public void onCommand(@NotNull Interaction interaction, @Optional @Argument("preset") @Nullable String preset) {
		IReplyCallback reply = interaction.getReplyCallback();
		if (reply == null) return;

		Fluctlight user = interaction.getFluctlight();
		java.util.Optional<Room> owned = registry.ownedBy(user.getId());
		if (preset == null || preset.isBlank()) {
			owned.ifPresentOrElse(room -> panel.reply(reply, user, room), () -> offer.show(reply, user));
			return;
		}

		java.util.Optional<Preset> found = setups.preset(user.getId(), preset);
		if (found.isEmpty()) {
			replies.warning(reply, PRESETS.unknown(Preset.cleanName(preset)));
			return;
		}

		if (owned.isPresent()) {
			rooms.apply(owned.get(), found.get().getSetup());
			replies.success(reply, PRESETS.loaded(found.get().getName()));
			return;
		}

		Member member = reply.getMember();
		if (member != null) offer.open(reply, user, member, found.get().getSetup());
	}
}
