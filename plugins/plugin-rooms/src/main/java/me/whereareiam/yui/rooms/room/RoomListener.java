package me.whereareiam.yui.rooms.room;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.conversation.Conversation;
import me.whereareiam.yui.api.event.conversation.ConversationClosedEvent;
import me.whereareiam.yui.rooms.Rooms;
import me.whereareiam.yui.rooms.channel.RoomDoors;
import net.dv8tion.jda.api.entities.channel.middleman.AudioChannel;
import net.dv8tion.jda.api.events.guild.voice.GuildVoiceUpdateEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * A member joining a door opens their room, or takes them to the one they own; a room's conversation that closed, by
 * standing empty, by its owner or by its channel being deleted, takes the room with it.
 */
@Component
@RequiredArgsConstructor
public class RoomListener extends ListenerAdapter {
	private final @NotNull RoomOpening opening;
	private final @NotNull RoomService rooms;
	private final @NotNull RoomDoors doors;

	@Override
	public void onGuildVoiceUpdate(@NotNull GuildVoiceUpdateEvent event) {
		AudioChannel joined = event.getChannelJoined();
		if (joined == null || event.getMember().getUser().isBot() || !doors.door(joined.getIdLong())) return;

		opening.entered(event.getMember(), joined);
	}

	@EventListener
	public void onClosed(@NotNull ConversationClosedEvent event) {
		Conversation conversation = event.getConversation();
		if (Rooms.ID.equals(conversation.getPurpose())) rooms.closed(conversation.getChannel().getIdLong());
	}
}
