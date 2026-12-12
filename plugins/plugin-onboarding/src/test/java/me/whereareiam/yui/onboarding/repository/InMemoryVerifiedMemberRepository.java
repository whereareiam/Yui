package me.whereareiam.yui.onboarding.repository;

import me.whereareiam.yui.onboarding.entity.VerifiedMemberEntity;

import java.util.HashMap;
import java.util.Map;

/**
 * {@code onboarding_members} in memory, for tests of what reads and changes the verified members without a database.
 */
public final class InMemoryVerifiedMemberRepository implements VerifiedMemberRepository {
	private final Map<Long, VerifiedMemberEntity> rows = new HashMap<>();

	@Override
	public boolean existsById(Long userId) {
		return rows.containsKey(userId);
	}

	@Override
	public VerifiedMemberEntity save(VerifiedMemberEntity member) {
		rows.put(member.getUserId(), member);

		return member;
	}

	@Override
	public void deleteById(Long userId) {
		rows.remove(userId);
	}
}
