package me.whereareiam.yui.rooms.action;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.action.ActionContext;
import me.whereareiam.yui.api.exception.ActionRefusedException;
import me.whereareiam.yui.rooms.message.GeneratedRoomMessages;
import me.whereareiam.yui.rooms.message.RoomMessages;
import me.whereareiam.yui.rooms.room.Room;
import me.whereareiam.yui.rooms.room.RoomRegistry;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * The room an action of its panel is about, for its owner alone: the room it was set off in, or the member's own when
 * it was set off elsewhere, such as on the panel {@code /room} shows. Anyone else is refused, told who owns the room or
 * that they own none.
 */
@Component
@RequiredArgsConstructor
public class OwnedRoom {
	private static final RoomMessages.Problems PROBLEMS = new GeneratedRoomMessages().problems();

	private final @NotNull RoomRegistry registry;

	/**
	 * @param context where the action was set off
	 * @return the room, which the member owns
	 * @throws ActionRefusedException when the member does not own the room, or owns none
	 */
	public @NotNull Room of(@NotNull ActionContext context) {
		long member = context.getMember().getId();
		Optional<Room> here = registry.at(context.getChannel().getIdLong());
		if (here.isPresent() && here.get().owner() != member)
			throw new ActionRefusedException(PROBLEMS.notOwner("<@" + here.get().owner() + ">"));

		return here.or(() -> registry.ownedBy(member)).orElseThrow(() -> new ActionRefusedException(PROBLEMS.noRoom()));
	}

	/**
	 * @param context where the action was set off
	 * @param picked  the users a picker gave, by id
	 * @return those of them who are members of the server and not bots
	 */
	public @NotNull List<Long> people(@NotNull ActionContext context, @NotNull Collection<Long> picked) {
		Guild guild = context.getInteraction().getGuild();
		if (guild == null) return List.of();

		return picked.stream()
				.map(guild::getMemberById)
				.filter(Objects::nonNull)
				.filter(member -> !member.getUser().isBot())
				.map(Member::getIdLong)
				.toList();
	}
}
