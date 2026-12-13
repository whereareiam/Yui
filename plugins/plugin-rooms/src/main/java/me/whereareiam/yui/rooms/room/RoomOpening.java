package me.whereareiam.yui.rooms.room;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.atlas.ref.CategoryRef;
import me.whereareiam.yui.api.conversation.ConversationService;
import me.whereareiam.yui.api.conversation.VoiceConversation;
import me.whereareiam.yui.rooms.Rooms;
import me.whereareiam.yui.rooms.channel.RoomDoors;
import me.whereareiam.yui.rooms.model.KeptRoom;
import me.whereareiam.yui.rooms.model.RoomSettings;
import me.whereareiam.yui.rooms.model.Setup;
import me.whereareiam.yui.rooms.panel.RoomPanel;
import me.whereareiam.yui.rooms.persistence.SetupStore;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.channel.concrete.Category;
import net.dv8tion.jda.api.entities.channel.middleman.AudioChannel;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Opens rooms as voice conversations of their owner: through a door, in the door's category, or through {@code /room}
 * and {@code rooms:open}, in the category of {@link RoomDoors}; from the member's last setup, a preset, or the server's
 * defaults for a first room. A member who owns a room is taken to it instead.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RoomOpening {
	private final Set<Long> opening = ConcurrentHashMap.newKeySet();

	private final @NotNull ConversationService conversations;
	private final @NotNull RoomRegistry registry;
	private final @NotNull RoomOptions options;
	private final @NotNull RoomPanel panel;
	private final @NotNull SetupStore setups;
	private final @NotNull RoomDoors doors;
	private final @NotNull ObjectProvider<RoomSettings> settings;

	/**
	 * A member joined a door: they are moved to the room they own, or one opens for them in the door's category.
	 *
	 * @param member the member
	 * @param door   the door
	 */
	public void entered(@NotNull Member member, @NotNull AudioChannel door) {
		Optional<Room> owned = registry.ownedBy(member.getIdLong());
		if (owned.isPresent()) {
			moveIn(member, owned.get());
			return;
		}

		Category category = door.getParentCategory();
		open(member, start(member.getIdLong()), category == null ? null : CategoryRef.of(category.getId()));
	}

	/**
	 * Opens a room for a member from {@code /room} or {@code rooms:open}.
	 *
	 * @param member the member
	 * @param setup  the setup it opens with
	 * @return the room, or failed when Conversations opens none, such as without a category
	 */
	public @NotNull CompletableFuture<Room> open(@NotNull Member member, @NotNull Setup setup) {
		return open(member, setup, doors.category().orElse(null));
	}

	/**
	 * @param member a member, by user id
	 * @return the setup their next room starts from: their last one, or the server's defaults
	 */
	public @NotNull Setup start(long member) {
		RoomSettings.Defaults defaults = settings.getObject().getDefaults();
		return setups.last(member).orElseGet(() -> Setup.first(defaults.getLeaving(), defaults.getLimit()));
	}

	private CompletableFuture<Room> open(Member member, Setup setup, @Nullable CategoryRef category) {
		long owner = member.getIdLong();
		Optional<Room> owned = registry.ownedBy(owner);
		if (owned.isPresent()) return CompletableFuture.completedFuture(owned.get());
		if (!opening.add(owner)) return CompletableFuture.failedFuture(new IllegalStateException(owner + " is opening a room already"));

		KeptRoom draft = KeptRoom.builder().setup(setup).build();

		return conversations.open(Rooms.ID, Map.of(owner, Room.OWNER), options.of(draft, owner, category))
				.thenApply(conversation -> switch (conversation) {
					case VoiceConversation voice -> opened(member, voice, setup);
					default -> throw new IllegalStateException("Conversations opened no voice channel for " + owner);
				})
				.whenComplete((room, failure) -> {
					opening.remove(owner);
					if (failure != null) log.warn("[Rooms] Could not open a room for {}: {}", owner, failure.getMessage());
				});
	}

	private Room opened(Member member, VoiceConversation conversation, Setup setup) {
		KeptRoom kept = KeptRoom.builder().channel(conversation.getChannel().getIdLong()).setup(setup).build();
		registry.add(kept);
		setups.remember(member.getIdLong(), setup);
		Room room = new Room(conversation, kept);
		panel.keep(room);
		if (member.getVoiceState() != null && member.getVoiceState().inAudioChannel()) moveIn(member, room);

		return room;
	}

	private void moveIn(Member member, Room room) {
		if (!(room.getConversation().getChannel() instanceof AudioChannel channel)) return;

		member.getGuild().moveVoiceMember(member, channel).queue(
				ignored -> {},
				failure -> log.warn("[Rooms] Could not move {} into their room: {}", member.getIdLong(), failure.getMessage())
		);
	}
}
