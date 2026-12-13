package me.whereareiam.yui.rooms.action;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import me.whereareiam.yui.api.action.ActionContext;
import me.whereareiam.yui.api.annotation.Action;
import me.whereareiam.yui.api.exception.ActionRefusedException;
import me.whereareiam.yui.api.message.Replies;
import me.whereareiam.yui.rooms.message.GeneratedRoomMessages;
import me.whereareiam.yui.rooms.message.GeneratedSettingsMessages;
import me.whereareiam.yui.rooms.message.RoomMessages;
import me.whereareiam.yui.rooms.message.SettingsMessages;
import me.whereareiam.yui.rooms.panel.RoomPanel;
import me.whereareiam.yui.rooms.room.Room;
import me.whereareiam.yui.rooms.room.RoomRegistry;
import me.whereareiam.yui.rooms.room.RoomService;
import me.whereareiam.yui.rooms.settings.RoomSettingsDialogs;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * The room-wide controls of a room's panel, for its owner alone: {@code rooms:settings} opens the room's Settings,
 * {@code rooms:lock} locks or unlocks it at once, and {@code rooms:hand-over} gives it to the member picked, unless they
 * own a room already.
 */
@Component
@RequiredArgsConstructor
public class ManageActions {
	private static final SettingsMessages SETTINGS = new GeneratedSettingsMessages();
	private static final RoomMessages.Problems PROBLEMS = new GeneratedRoomMessages().problems();

	private final @NotNull OwnedRoom owned;
	private final @NotNull RoomRegistry registry;
	private final @NotNull RoomService rooms;
	private final @NotNull RoomSettingsDialogs dialogs;
	private final @NotNull Replies replies;

	@Action(RoomPanel.SETTINGS)
	public void settings(@NotNull ActionContext context) {
		Room room = owned.of(context);
		Member member = context.getInteraction().getMember();
		if (member == null) throw new ActionRefusedException(PROBLEMS.noRoom());

		dialogs.open(context.getInteraction(), context.getMember(), member, room);
	}

	@Action(RoomPanel.LOCK)
	public void lock(@NotNull ActionContext context) {
		rooms.toggleLock(owned.of(context));
		replies.success(context.getInteraction(), SETTINGS.applied());
	}

	@Action(RoomPanel.HAND_OVER)
	public void handOver(@NotNull ActionContext context, @NotNull Pick input) {
		Room room = owned.of(context);
		if (owned.people(context, List.of(input.getMember())).isEmpty()) throw new ActionRefusedException(PROBLEMS.notMember());
		if (input.getMember() != room.owner() && !registry.free(input.getMember())) throw new ActionRefusedException(PROBLEMS.owns());

		IReplyCallback interaction = context.getInteraction();
		interaction.deferReply(true).queue();
		rooms.handOver(room, input.getMember()).whenComplete((ignored, failure) -> {
			if (failure != null) replies.warning(interaction, PROBLEMS.owns());
			else replies.success(interaction, SETTINGS.applied());
		});
	}

	/**
	 * What {@code rooms:hand-over} takes: the member its picker picked.
	 */
	@Value
	public static class Pick {
		/**
		 * The member, by user id.
		 */
		long member;

		@JsonCreator
		public Pick(@JsonProperty("member") long member) {
			this.member = member;
		}
	}
}
