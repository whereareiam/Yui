package me.whereareiam.yui.rooms.repository;

import me.whereareiam.yui.rooms.entity.BarredMemberEntity;
import org.springframework.data.repository.Repository;

import java.util.List;

/**
 * The rows of {@code rooms_barred}, the members owners kicked from their rooms.
 */
public interface BarredMemberRepository extends Repository<BarredMemberEntity, BarredMemberEntity.Key> {
	List<BarredMemberEntity> findAll();

	BarredMemberEntity save(BarredMemberEntity member);

	void deleteByChannelId(Long channelId);
}
