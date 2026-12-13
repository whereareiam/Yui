package me.whereareiam.yui.rooms.settings;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.dialog.DialogPage;
import me.whereareiam.yui.api.dialog.DialogService;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.api.model.config.languages.Languages;
import me.whereareiam.yui.rooms.channel.RoomTexts;
import me.whereareiam.yui.rooms.panel.RoomView;
import me.whereareiam.yui.rooms.room.Room;
import me.whereareiam.yui.rooms.room.RoomRegistry;
import me.whereareiam.yui.rooms.room.RoomService;
import me.whereareiam.yui.rooms.type.Departure;
import net.dv8tion.jda.api.components.selections.StringSelectMenu;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Opens a room's Settings for its owner, filled with the room's setup and what the owner may pick from. The pages are
 * the beans of {@link DialogPage} for a {@link SettingsDraft}, in their {@code @Order}.
 */
@Component
@RequiredArgsConstructor
public class RoomSettingsDialogs {
	private final @NotNull DialogService dialogs;
	private final @NotNull List<DialogPage<SettingsDraft>> pages;
	private final @NotNull RoomRegistry registry;
	private final @NotNull RoomService rooms;
	private final @NotNull RoomTexts words;
	private final @NotNull TextService texts;
	private final @NotNull RoomView view;
	private final @NotNull ObjectProvider<Languages> languages;

	/**
	 * @param interaction the click that opens it, not answered yet
	 * @param owner       the room's owner
	 * @param member      the owner's membership, whose roles they may pick
	 * @param room        the room
	 */
	public void open(@NotNull IReplyCallback interaction, @NotNull Fluctlight owner, @NotNull Member member, @NotNull Room room) {
		SettingsChoices choices = new SettingsChoices(
				words.memberName(room.owner()),
				roles(member, room),
				languages.getObject().all().keySet().stream().limit(StringSelectMenu.OPTIONS_MAX_AMOUNT).toList(),
				heirs(room)
		);

		SettingsDraft draft = new SettingsDraft(room.channel(), room.setup(), choices);
		dialogs.open(interaction, owner, new SettingsDialog(draft, pages, registry, rooms, words, view, texts));
	}

	// The roles the owner holds, and those the room is limited to already.
	private static Map<Long, String> roles(Member member, Room room) {
		Map<Long, String> choices = new LinkedHashMap<>();
		room.setup().getRoles().forEach(id -> {
			Role role = member.getGuild().getRoleById(id);
			if (role != null) choices.put(id, role.getName());
		});
		member.getRoles().stream()
				.filter(role -> !role.isManaged() && !role.isPublicRole())
				.forEach(role -> choices.putIfAbsent(role.getIdLong(), role.getName()));

		Map<Long, String> limited = new LinkedHashMap<>();
		choices.entrySet().stream()
				.limit(StringSelectMenu.OPTIONS_MAX_AMOUNT)
				.forEach(entry -> limited.put(entry.getKey(), entry.getValue()));

		return limited;
	}

	// The members in the room besides the owner, and the heir named already.
	private Map<Long, String> heirs(Room room) {
		Map<Long, String> choices = new LinkedHashMap<>();
		long heir = room.setup().getHeir();
		if (room.setup().getDeparture() == Departure.PASS_TO && heir != 0) choices.put(heir, words.memberName(heir));
		room.present().stream().filter(id -> id != room.owner()).forEach(id -> choices.putIfAbsent(id, words.memberName(id)));

		return choices;
	}
}
