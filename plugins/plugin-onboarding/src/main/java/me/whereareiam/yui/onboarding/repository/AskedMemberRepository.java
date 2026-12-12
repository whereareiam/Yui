package me.whereareiam.yui.onboarding.repository;

import me.whereareiam.yui.onboarding.entity.AskedMemberEntity;
import org.springframework.data.repository.Repository;

/**
 * The rows of {@code onboarding_asked}, the members onboarding was started for, as {@code AskedMembers} reads and
 * writes them.
 */
public interface AskedMemberRepository extends Repository<AskedMemberEntity, Long> {
	boolean existsById(Long userId);

	AskedMemberEntity save(AskedMemberEntity member);
}
