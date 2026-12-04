package me.whereareiam.yui.onboarding.repository;

import me.whereareiam.yui.onboarding.entity.VerifiedMemberEntity;
import org.springframework.data.repository.Repository;

/**
 * The rows of {@code onboarding_members}, the members who finished onboarding, by user id, as {@code VerifiedMembers}
 * reads and changes them: whether a member is there, one saved, one removed.
 */
public interface VerifiedMemberRepository extends Repository<VerifiedMemberEntity, Long> {
	boolean existsById(Long userId);

	VerifiedMemberEntity save(VerifiedMemberEntity member);

	void deleteById(Long userId);
}
