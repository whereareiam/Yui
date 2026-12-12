package me.whereareiam.yui.assistant.repository;

import me.whereareiam.yui.assistant.entity.TurnEntity;
import org.springframework.data.domain.Limit;
import org.springframework.data.repository.Repository;

import java.util.List;

/**
 * Members' own histories with agents.
 */
public interface TurnRepository extends Repository<TurnEntity, Long> {
	List<TurnEntity> findByAgentAndMemberIdOrderByIdDesc(String agent, String memberId, Limit limit);

	TurnEntity save(TurnEntity turn);
}
