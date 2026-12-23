package me.whereareiam.yui.onboarding.service;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.fact.FactSource;
import me.whereareiam.yui.api.fact.Facts;
import me.whereareiam.yui.onboarding.api.MemberVerifiedEvent;
import me.whereareiam.yui.onboarding.entity.VerifiedMemberEntity;
import me.whereareiam.yui.onboarding.repository.VerifiedMemberRepository;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.time.Clock;

/**
 * Owns the fact that a member is verified: keeps it in {@code onboarding_members}, says when it changes, and
 * forgets it for a cleared profile.
 */
@Component
@RequiredArgsConstructor
public class VerifiedMembers implements FactSource {
	/**
	 * The fact, named as its condition is.
	 */
	public static final String FACT = "onboarding:verified";

	private final VerifiedMemberRepository members;
	private final Facts facts;
	private final ApplicationEventPublisher events;
	private final Clock clock;

	public boolean isVerified(long member) {
		return members.existsById(member);
	}

	/**
	 * Records that the member finished onboarding, announces the fact and the verification.
	 */
	public void verify(long member) {
		members.save(new VerifiedMemberEntity(member, clock.instant()));
		facts.changed(member, this);
		events.publishEvent(new MemberVerifiedEvent(member));
	}

	@Override
	public @NotNull String fact() {
		return FACT;
	}

	@Override
	public void forget(long member) {
		members.deleteById(member);
	}
}
