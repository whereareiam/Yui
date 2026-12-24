package me.whereareiam.yui.links.onboarding;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.plugin.optional.WithPlugin;
import me.whereareiam.yui.links.member.model.LinkEvent;
import me.whereareiam.yui.onboarding.api.OnboardingService;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Offers the step for the members verified before, whom Onboarding asks when its settings say so. It waits until who is
 * linked is known of every target, so that no conversation opens with a member who has nothing left to link.
 */
@Component
@RequiredArgsConstructor
@WithPlugin("onboarding")
class EarlierMembersOffer {
	private final @NotNull AskedTargets targets;
	private final @NotNull OnboardingService onboarding;
	private final @NotNull AtomicBoolean offered = new AtomicBoolean();

	@EventListener
	public void onListed(@NotNull LinkEvent.Listed listed) {
		if (targets.all().isEmpty() || !targets.isKnown()) return;

		if (offered.compareAndSet(false, true))
			onboarding.offer(LinkStep.ID, member -> !targets.open(member).isEmpty());
	}
}
