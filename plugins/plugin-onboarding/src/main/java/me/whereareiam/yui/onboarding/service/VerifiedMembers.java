package me.whereareiam.yui.onboarding.service;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.atlas.ref.RoleRef;
import me.whereareiam.yui.api.fact.FactRole;
import me.whereareiam.yui.api.fact.FactSource;
import me.whereareiam.yui.api.fact.Facts;
import me.whereareiam.yui.onboarding.api.MemberVerifiedEvent;
import me.whereareiam.yui.onboarding.entity.VerifiedMemberEntity;
import me.whereareiam.yui.onboarding.model.OnboardingSettings;
import me.whereareiam.yui.onboarding.repository.VerifiedMemberRepository;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.List;
import java.util.Optional;

/**
 * Owns the fact that a member is verified: keeps it in {@code onboarding_members} and answers Yui, as a
 * {@link FactSource}, that a verified member holds the verified role, so Yui gives it back to one who rejoins and
 * takes it from a cleared profile.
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
	private final ObjectProvider<OnboardingSettings> settings;
	private final ApplicationEventPublisher events;
	private final Clock clock;

	public boolean isVerified(long member) {
		return members.existsById(member);
	}

	/**
	 * Records that the member finished onboarding, announces the fact, which gives the role, and the verification.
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
	public @NotNull List<FactRole> roles(long member) {
		return role().map(role -> List.of(new FactRole(role, isVerified(member), null))).orElse(List.of());
	}

	/**
	 * @return the role verified members hold, empty when {@code onboarding.yml} sets none
	 */
	public @NotNull Optional<RoleRef> role() {
		return Optional.ofNullable(settings.getObject().getVerifiedRole());
	}

	@Override
	public void forget(long member) {
		members.deleteById(member);
	}
}
