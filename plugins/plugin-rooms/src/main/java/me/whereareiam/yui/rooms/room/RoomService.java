package me.whereareiam.yui.rooms.room;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.Reloadable;
import me.whereareiam.yui.api.conversation.ConversationService;
import me.whereareiam.yui.api.conversation.VoiceConversation;
import me.whereareiam.yui.rooms.channel.RoomEntries;
import me.whereareiam.yui.rooms.channel.RoomTexts;
import me.whereareiam.yui.rooms.departure.LeavingPrompt;
import me.whereareiam.yui.rooms.model.KeptRoom;
import me.whereareiam.yui.rooms.model.Setup;
import me.whereareiam.yui.rooms.panel.RoomNotices;
import me.whereareiam.yui.rooms.panel.RoomPanel;
import me.whereareiam.yui.rooms.persistence.SetupStore;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.channel.middleman.AudioChannel;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * What a room's owner changes, and what is decided for a room: a new setup, invites, kicks, the lock, handing it over
 * and closing it. Each change is kept, brought to the room's conversation, shown on its panel and, where others should
 * know, said in its chat. On {@code /yui reload} every open room lets in anew whom its category does.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RoomService implements Reloadable {
	private final @NotNull ConversationService conversations;
	private final @NotNull RoomRegistry registry;
	private final @NotNull RoomEntries entries;
	private final @NotNull RoomTexts words;
	private final @NotNull SetupStore setups;
	private final @NotNull RoomPanel panel;
	private final @NotNull RoomNotices notices;
	private final @NotNull LeavingPrompt leaving;

	@Override
	public void reload() {
		registry.all().forEach(this::admit);
	}

	/**
	 * Keeps a room whose conversation just opened: its category is known now that its channel is made, so it lets in whom
	 * its setup does, and its panel is posted.
	 *
	 * @param conversation the voice conversation
	 * @param owner        its owner, by user id
	 * @param setup        what it opened with, which the owner's next room also starts from
	 * @return the room
	 */
	public @NotNull Room opened(@NotNull VoiceConversation conversation, long owner, @NotNull Setup setup) {
		KeptRoom kept = KeptRoom.builder().channel(conversation.getChannel().getIdLong()).setup(setup).build();
		registry.add(kept);
		setups.remember(owner, setup);
		Room room = new Room(conversation, kept);
		admit(room);
		panel.keep(room);

		return room;
	}

	/**
	 * Gives a room a new setup, which the owner's next room also starts from.
	 *
	 * @param room  the room
	 * @param setup its setup
	 */
	public void apply(@NotNull Room room, @NotNull Setup setup) {
		Room changed = registry.update(room, kept -> kept.toBuilder().setup(setup).build());
		setups.remember(changed.owner(), setup);

		String name = words.name(setup, words.memberName(changed.owner()));
		changed.getConversation().rename(name).exceptionally(failure -> failed(changed, "rename", failure));
		changed.getConversation().limitUsers(setup.getLimit()).exceptionally(failure -> failed(changed, "limit", failure));
		admit(changed);
		panel.redraw(changed);
	}

	/**
	 * Lets members in, whatever the room's rule, and mentions them in its chat.
	 *
	 * @param room    the room
	 * @param members the members, by user id
	 */
	public void invite(@NotNull Room room, @NotNull Collection<Long> members) {
		List<Long> guests = members.stream().filter(member -> member != room.owner()).toList();
		Room changed = registry.update(room, kept -> kept.toBuilder()
				.clearBarred().barred(kept.getBarred().stream().filter(member -> !guests.contains(member)).toList())
				.build());
		CompletableFuture.allOf(guests.stream().map(member -> changed.getConversation().add(member, Room.GUEST))
						.toArray(CompletableFuture[]::new))
				.thenRun(() -> {
					admit(changed);
					panel.redraw(changed);
					notices.invited(changed, guests);
				})
				.exceptionally(failure -> failed(changed, "invite", failure));
	}

	/**
	 * Moves members out of a room and keeps them out while it lives, until they are invited again.
	 *
	 * @param room    the room
	 * @param members the members, by user id
	 */
	public void kick(@NotNull Room room, @NotNull Collection<Long> members) {
		List<Long> kicked = members.stream().filter(member -> member != room.owner()).toList();
		Room changed = registry.update(room, kept -> kept.toBuilder().barred(kicked).build());
		CompletableFuture.allOf(kicked.stream().map(member -> changed.getConversation().remove(member))
						.toArray(CompletableFuture[]::new))
				.thenRun(() -> {
					admit(changed);
					panel.redraw(changed);
					moveOut(changed, kicked);
					notices.kicked(changed, kicked);
				})
				.exceptionally(failure -> failed(changed, "kick", failure));
	}

	/**
	 * Locks a room so nobody new joins but invited members, or unlocks it.
	 *
	 * @param room the room
	 */
	public void toggleLock(@NotNull Room room) {
		Room changed = registry.update(room, kept -> kept.toBuilder().locked(!kept.isLocked()).build());
		admit(changed);
		panel.keep(changed);
	}

	/**
	 * Hands a room to another member, who is no longer barred nor named its heir, and says so in its chat. The owner
	 * stays invited, and is no longer asked what happens to the room.
	 *
	 * @param room   the room
	 * @param member the new owner, by user id
	 * @return completes once it is theirs; refused by Conversations for a member who owns a room
	 */
	public @NotNull CompletableFuture<Void> handOver(@NotNull Room room, long member) {
		long owner = room.owner();
		if (member == owner) return CompletableFuture.completedFuture(null);

		return room.getConversation().add(member, Room.OWNER)
				.thenCompose(ignored -> room.getConversation().add(owner, Room.GUEST))
				.thenRun(() -> {
					Room changed = registry.update(room, kept -> handedTo(kept, member));
					leaving.cancel(changed.channel());
					admit(changed);
					panel.keep(changed);
					notices.handedOver(changed, member);
				});
	}

	/**
	 * Closes a room: its conversation closes, which deletes its channel.
	 *
	 * @param room the room
	 */
	public void close(@NotNull Room room) {
		conversations.close(room.getConversation());
	}

	/**
	 * A room's conversation closed: its panel goes and it is forgotten.
	 *
	 * @param channel the room's channel, by id
	 */
	public void closed(long channel) {
		leaving.cancel(channel);
		panel.drop(channel);
		registry.remove(channel);
	}

	// Lets in whom the room's setup and its category do now.
	private void admit(Room room) {
		room.getConversation().access(entries.of(room.getKept())).exceptionally(failure -> failed(room, "access", failure));
	}

	private void moveOut(Room room, List<Long> members) {
		if (!(room.getConversation().getChannel() instanceof AudioChannel channel)) return;

		channel.getMembers().stream()
				.filter(member -> members.contains(member.getIdLong()))
				.forEach(member -> channel.getGuild().kickVoiceMember(member).queue(ignored -> {}, failure -> moveFailed(member, failure)));
	}

	private static void moveFailed(Member member, Throwable failure) {
		log.warn("[Rooms] Could not move {} out of their room: {}", member.getIdLong(), failure.getMessage());
	}

	private static KeptRoom handedTo(KeptRoom kept, long member) {
		return kept.toBuilder()
				.setup(kept.getSetup().getHeir() == member ? kept.getSetup().toBuilder().heir(0).build() : kept.getSetup())
				.clearBarred().barred(kept.getBarred().stream().filter(barred -> barred != member).toList())
				.build();
	}

	private static Void failed(Room room, String change, Throwable failure) {
		log.warn("[Rooms] Could not {} room {}: {}", change, room.channel(), failure.getMessage());
		return null;
	}
}
