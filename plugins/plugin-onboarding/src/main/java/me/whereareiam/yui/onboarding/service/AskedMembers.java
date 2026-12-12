package me.whereareiam.yui.onboarding.service;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.onboarding.entity.AskedMemberEntity;
import me.whereareiam.yui.onboarding.repository.AskedMemberRepository;
import org.springframework.stereotype.Component;

import java.time.Clock;

/**
 * Owns the fact that onboarding was started for a member, whether they finished or not, so that
 * {@code earlier-members: ask-once} asks nobody twice.
 */
@Component
@RequiredArgsConstructor
public class AskedMembers {
	private final AskedMemberRepository members;
	private final Clock clock = Clock.systemUTC();

	public boolean wasAsked(long member) {
		return members.existsById(member);
	}

	public void asked(long member) {
		if (!members.existsById(member)) members.save(new AskedMemberEntity(member, clock.instant()));
	}
}
