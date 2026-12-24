package me.whereareiam.yui.identica.repository;

import me.whereareiam.yui.identica.entity.LoginQuestionEntity;
import org.springframework.data.repository.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * The rows of {@code identica_questions}, the logins that wait for a member's answer.
 */
public interface LoginQuestionRepository extends Repository<LoginQuestionEntity, String> {
	Optional<LoginQuestionEntity> findById(String id);

	Optional<LoginQuestionEntity> findByNetworkAndQuestion(String network, String question);

	List<LoginQuestionEntity> findByExpiresAtBefore(Instant time);

	LoginQuestionEntity save(LoginQuestionEntity question);

	void deleteById(String id);
}
