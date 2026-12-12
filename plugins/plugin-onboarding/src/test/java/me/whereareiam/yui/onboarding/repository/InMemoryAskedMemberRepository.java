package me.whereareiam.yui.onboarding.repository;

import me.whereareiam.yui.onboarding.entity.AskedMemberEntity;

import java.util.HashMap;
import java.util.Map;

/**
 * {@code onboarding_asked} in memory, for tests of what records the members onboarding was started for.
 */
public final class InMemoryAskedMemberRepository implements AskedMemberRepository {
	private final Map<Long, AskedMemberEntity> rows = new HashMap<>();

	@Override
	public boolean existsById(Long userId) {
		return rows.containsKey(userId);
	}

	@Override
	public AskedMemberEntity save(AskedMemberEntity member) {
		rows.put(member.getUserId(), member);

		return member;
	}
}
