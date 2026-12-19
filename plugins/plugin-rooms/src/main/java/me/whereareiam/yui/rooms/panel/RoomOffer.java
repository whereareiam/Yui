package me.whereareiam.yui.rooms.panel;

import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.action.ActionButton;
import me.whereareiam.yui.api.action.ActionMenu;
import me.whereareiam.yui.api.message.Replies;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.model.config.Conversations;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.api.panel.Panel;
import me.whereareiam.yui.api.panel.PanelDrawing;
import me.whereareiam.yui.api.panel.PanelService;
import me.whereareiam.yui.rooms.channel.RoomDoors;
import me.whereareiam.yui.rooms.message.GeneratedPanelMessages;
import me.whereareiam.yui.rooms.message.GeneratedRoomMessages;
import me.whereareiam.yui.rooms.message.PanelMessages;
import me.whereareiam.yui.rooms.message.RoomMessages;
import me.whereareiam.yui.rooms.model.Preset;
import me.whereareiam.yui.rooms.model.Setup;
import me.whereareiam.yui.rooms.persistence.SetupStore;
import me.whereareiam.yui.rooms.room.Room;
import me.whereareiam.yui.rooms.room.RoomOpening;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Opening a room from {@code /room} or {@code rooms:open}: the offer a member without a room reads, with
 * {@code rooms:open} as a button that opens one from their last setup and as a menu of their presets, and the reply
 * once it opened.
 */
@Component
@RequiredArgsConstructor
public class RoomOffer {
	/**
	 * The action that opens a member's room.
	 */
	public static final String OPEN = "open";

	/**
	 * The input of {@link #OPEN}, a preset to open the room with.
	 */
	public static final String PRESET = "preset";

	private static final RoomMessages.Opening OPENING = new GeneratedRoomMessages().opening();
	private static final PanelMessages.Presets PRESETS = new GeneratedPanelMessages().presets();
	private static final RoomMessages.Problems PROBLEMS = new GeneratedRoomMessages().problems();

	private final @NotNull PanelService panels;
	private final @NotNull RoomOpening opening;
	private final @NotNull RoomDoors doors;
	private final @NotNull SetupStore setups;
	private final @NotNull Replies replies;
	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;
	private final @NotNull ObjectProvider<Conversations> conversations;

	/**
	 * Offers a member without a room to open one, in a reply only they see.
	 *
	 * @param interaction what is answered, not answered yet
	 * @param user        the member
	 */
	public void show(@NotNull IReplyCallback interaction, @NotNull Fluctlight user) {
		Panel.PanelBuilder offer = Panel.builder()
				.id("offer-" + user.getId())
				.content((PanelDrawing) () -> List.of(offer(user)))
				.control(ActionButton.builder().action(RoomPanel.action(OPEN)).build());
		List<Preset> presets = setups.presets(user.getId()).stream().limit(ActionMenu.MAX_OPTIONS).toList();
		if (!presets.isEmpty()) offer.control(presets(presets));

		panels.reply(interaction, user, offer.build());
	}

	/**
	 * Opens a member's room and tells them in a reply where it is.
	 *
	 * @param interaction what is answered, not answered yet
	 * @param user        the member
	 * @param member      their membership
	 * @param setup       the setup it opens with
	 */
	public void open(@NotNull IReplyCallback interaction, @NotNull Fluctlight user, @NotNull Member member, @NotNull Setup setup) {
		interaction.deferReply(true).queue();
		opening.open(member, setup).whenComplete((room, failure) -> {
			if (failure != null) replies.error(interaction, PROBLEMS.notOpened());
			else replies.success(interaction, opened(room));
		});
	}

	private Message opened(Room room) {
		String mention = "<#" + room.channel() + ">";
		Duration empty = conversations.getObject().getDefaults().getVoice().getEmpty();

		return empty == null ? OPENING.ready(mention) : OPENING.created(mention, empty.toString());
	}

	private MessageEmbed offer(Fluctlight user) {
		String description = doors.first()
				.map(door -> texts.resolve(OPENING.description(door.getAsMention()), user))
				.orElseGet(() -> texts.resolve(OPENING.noDoor(), user));

		return embeds.info().setTitle(texts.resolve(OPENING.title(), user)).setDescription(description).build();
	}

	private static ActionMenu presets(List<Preset> presets) {
		ActionMenu.ActionMenuBuilder menu = ActionMenu.builder()
				.action(RoomPanel.action(OPEN))
				.input(PRESET)
				.label(OPENING.fromPreset());
		presets.forEach(preset -> menu.option(new ActionMenu.Option(preset.getName(), PRESETS.load(preset.getName()))));

		return menu.build();
	}
}
