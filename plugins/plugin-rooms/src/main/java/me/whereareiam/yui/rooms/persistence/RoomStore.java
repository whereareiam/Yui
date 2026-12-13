package me.whereareiam.yui.rooms.persistence;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.rooms.entity.BarredMemberEntity;
import me.whereareiam.yui.rooms.entity.RoomEntity;
import me.whereareiam.yui.rooms.entity.SetupColumns;
import me.whereareiam.yui.rooms.model.KeptRoom;
import me.whereareiam.yui.rooms.repository.BarredMemberRepository;
import me.whereareiam.yui.rooms.repository.RoomRepository;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Keeps what Rooms knows of the open rooms in the database, so it survives a restart: each room's setup and lock, and
 * the members kicked from it.
 */
@Component
@RequiredArgsConstructor
public class RoomStore {
	private final @NotNull RoomRepository rooms;
	private final @NotNull BarredMemberRepository barred;

	/**
	 * @return every room kept
	 */
	@Transactional(readOnly = true)
	public @NotNull List<KeptRoom> all() {
		Map<Long, Set<Long>> byRoom = barred.findAll().stream().collect(Collectors.groupingBy(BarredMemberEntity::getChannelId,
				Collectors.mapping(BarredMemberEntity::getUserId, Collectors.toSet())));

		return rooms.findAll().stream().map(room -> KeptRoom.builder()
				.channel(room.getChannelId())
				.setup(room.getSetup().toSetup())
				.barred(byRoom.getOrDefault(room.getChannelId(), Set.of()))
				.locked(room.isLocked())
				.build()).toList();
	}

	/**
	 * Keeps a room as it is now.
	 *
	 * @param room the room
	 */
	@Transactional
	public void save(@NotNull KeptRoom room) {
		rooms.save(new RoomEntity(room.getChannel(), room.isLocked(), SetupColumns.of(room.getSetup())));
		barred.deleteByChannelId(room.getChannel());
		room.getBarred().forEach(member -> barred.save(new BarredMemberEntity(room.getChannel(), member)));
	}

	/**
	 * Forgets a room.
	 *
	 * @param channel the room's channel, by id
	 */
	@Transactional
	public void remove(long channel) {
		barred.deleteByChannelId(channel);
		rooms.deleteById(channel);
	}
}
