package me.whereareiam.yui.assistant.repository;

import me.whereareiam.yui.assistant.entity.NoteEntity;
import org.springframework.data.domain.Limit;
import org.springframework.data.repository.Repository;

import java.util.List;

/**
 * The notes agents keep about members.
 */
public interface NoteRepository extends Repository<NoteEntity, Long> {
	List<NoteEntity> findByAgentAndMemberIdOrderByIdDesc(String agent, String memberId, Limit limit);

	NoteEntity save(NoteEntity note);
}
