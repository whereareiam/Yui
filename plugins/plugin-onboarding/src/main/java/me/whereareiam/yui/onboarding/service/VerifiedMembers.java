package me.whereareiam.yui.onboarding.service;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.atlas.Atlas;
import me.whereareiam.yui.api.atlas.ref.RoleRef;
import me.whereareiam.yui.api.event.FactChangedEvent;
import me.whereareiam.yui.api.model.FactRole;
import me.whereareiam.yui.api.service.FactRoles;
import me.whereareiam.yui.onboarding.api.MemberVerifiedEvent;
import me.whereareiam.yui.onboarding.entity.VerifiedMemberEntity;
import me.whereareiam.yui.onboarding.model.OnboardingSettings;
import me.whereareiam.yui.onboarding.repository.VerifiedMemberRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.List;

/**
 * Owns the fact that a member is verified: keeps it in {@code onboarding_members}, makes the verified role follow it
 * through core's {@link FactRoles}, and announces each change as a {@link FactChangedEvent}.
 */
@Component
@RequiredArgsConstructor
public class VerifiedMembers {
	/**
	 * The fact, as the role log and the audit trail name it.
	 */
	public static final String FACT = "verified";

	/**
	 * The fact, as {@link FactChangedEvent} names it: like its condition.
	 */
	public static final String CHANGED_FACT = "onboarding:verified";

	private final VerifiedMemberRepository members;
	private final FactRoles roles;
	private final ObjectProvider<OnboardingSettings> settings;
	private final ApplicationEventPublisher events;
	private final Atlas atlas;
	private final Clock clock = Clock.systemUTC();

	public boolean isVerified(long member) {
		return members.existsById(member);
	}

	/**
	 * Records that the member finished onboarding, gives the role and announces it.
	 */
	public void verify(long member) {
		members.save(new VerifiedMemberEntity(member, clock.instant()));
		hold(member, true);
		events.publishEvent(new FactChangedEvent(member, CHANGED_FACT));
		events.publishEvent(new MemberVerifiedEvent(member));
	}

	/**
	 * Gives the role again to a verified member, such as one who rejoined.
	 */
	public void restore(long member) {
		hold(member, true);
	}

	/**
	 * Forgets that the member was verified and takes the role.
	 */
	public void forget(long member) {
		members.deleteById(member);
		hold(member, false);
		events.publishEvent(new FactChangedEvent(member, CHANGED_FACT));
	}

	private void hold(long member, boolean holds) {
		RoleRef role = settings.getObject().getVerifiedRole();
		if (role == null) return;

		roles.hold(member, List.of(new FactRole(String.valueOf(atlas.id(role)), holds, FACT)));
	}
}
