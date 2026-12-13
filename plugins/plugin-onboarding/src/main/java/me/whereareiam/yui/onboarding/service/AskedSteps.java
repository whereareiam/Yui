package me.whereareiam.yui.onboarding.service;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.onboarding.entity.AskedStepEntity;
import me.whereareiam.yui.onboarding.journey.step.WelcomeStep;
import me.whereareiam.yui.onboarding.repository.AskedStepRepository;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Owns which steps of onboarding each member was asked: every step a member enters is recorded, in their onboarding
 * or asked again ({@code OnboardingService#ask}), so that {@code OnboardingService#askOnce} asks nobody a step twice.
 * The steps a running journey asks again are marked, so that the journey rebuilt after a restart asks the same ones, and
 * the welcome step of an onboarding that began for an earlier member is marked so, also over a restart.
 */
@Component
@RequiredArgsConstructor
public class AskedSteps {
	private final AskedStepRepository steps;
	private final Clock clock;

	/**
	 * @return the steps the member's running onboarding asks again; empty when they onboard in full or not at all
	 */
	public @NotNull Set<String> running(long member) {
		return steps.findByUserId(member).stream()
				.filter(AskedStepEntity::isRunning)
				.map(AskedStepEntity::getStep)
				.collect(Collectors.toUnmodifiableSet());
	}

	/**
	 * @return whether the member was ever asked the step
	 */
	public boolean wasAsked(long member, @NotNull String step) {
		return steps.existsById(new AskedStepEntity.Key(member, step));
	}

	/**
	 * The member's onboarding starts and asks these steps again.
	 */
	public void ask(long member, @NotNull Collection<String> asked) {
		asked.forEach(step -> steps.save(new AskedStepEntity(member, step, clock.instant(), true, false)));
	}

	/**
	 * The member entered the step, which counts as asked from now on.
	 */
	public void entered(long member, @NotNull String step) {
		if (!wasAsked(member, step)) steps.save(new AskedStepEntity(member, step, clock.instant(), false, false));
	}

	/**
	 * The member's onboarding began as one of an earlier member: their welcome step counts as asked, as such.
	 */
	public void askedAsEarlier(long member) {
		AskedStepEntity.Key key = new AskedStepEntity.Key(member, WelcomeStep.ID);
		Instant at = steps.findById(key).map(AskedStepEntity::getAskedAt).orElseGet(clock::instant);
		steps.save(new AskedStepEntity(member, WelcomeStep.ID, at, false, true));
	}

	/**
	 * @return whether the member's onboarding began as one of an earlier member
	 */
	public boolean wasAskedAsEarlier(long member) {
		return steps.findById(new AskedStepEntity.Key(member, WelcomeStep.ID)).map(AskedStepEntity::isEarlier).orElse(false);
	}

	/**
	 * The member's onboarding ended; the steps it asked again stay asked.
	 */
	public void ended(long member) {
		steps.findByUserId(member).stream()
				.filter(AskedStepEntity::isRunning)
				.forEach(row -> steps.save(new AskedStepEntity(member, row.getStep(), row.getAskedAt(), false, row.isEarlier())));
	}
}
