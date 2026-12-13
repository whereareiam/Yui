package me.whereareiam.yui.rooms.action;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import me.whereareiam.yui.api.action.ActionContext;
import me.whereareiam.yui.api.annotation.Action;
import me.whereareiam.yui.api.message.Replies;
import me.whereareiam.yui.rooms.message.GeneratedSettingsMessages;
import me.whereareiam.yui.rooms.panel.RoomPanel;
import me.whereareiam.yui.rooms.room.RoomService;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * The member pickers of a room's panel, for its owner alone: {@code rooms:invite} lets the members picked in whatever
 * the room's rule, and {@code rooms:kick} moves them out and keeps them out while the room lives.
 */
@Component
@RequiredArgsConstructor
public class MemberActions {
	private final @NotNull OwnedRoom owned;
	private final @NotNull RoomService rooms;
	private final @NotNull Replies replies;

	@Action(RoomPanel.INVITE)
	public void invite(@NotNull ActionContext context, @NotNull Picks input) {
		rooms.invite(owned.of(context), owned.people(context, input.getMembers()));
		replies.success(context.getInteraction(), new GeneratedSettingsMessages().applied());
	}

	@Action(RoomPanel.KICK)
	public void kick(@NotNull ActionContext context, @NotNull Picks input) {
		rooms.kick(owned.of(context), owned.people(context, input.getMembers()));
		replies.success(context.getInteraction(), new GeneratedSettingsMessages().applied());
	}

	/**
	 * What {@code rooms:invite} and {@code rooms:kick} take: the members their picker picked.
	 */
	@Value
	public static class Picks {
		/**
		 * The members, by user id.
		 */
		@NotNull List<Long> members;

		@JsonCreator
		public Picks(@JsonProperty("members") @NotNull List<Long> members) {
			this.members = List.copyOf(members);
		}
	}
}
