package me.whereareiam.yui.rooms.repository;

import me.whereareiam.yui.rooms.entity.RoomEntity;
import org.springframework.data.repository.Repository;

import java.util.List;

/**
 * The rows of {@code rooms_rooms}, the rooms that are open.
 */
public interface RoomRepository extends Repository<RoomEntity, Long> {
	List<RoomEntity> findAll();

	RoomEntity save(RoomEntity room);

	void deleteById(Long channelId);
}
