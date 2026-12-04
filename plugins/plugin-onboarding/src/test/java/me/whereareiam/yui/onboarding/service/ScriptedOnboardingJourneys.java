package me.whereareiam.yui.onboarding.service;

import me.whereareiam.yui.onboarding.journey.OnboardingJourneys;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * Onboarding's journeys without Yui's journey machinery: who is in onboarding is a set, a start adds the member to it
 * unless the test said no conversation opens, and a cancellation takes them out. It answers everything
 * {@link DefaultOnboardingService} asks of the journeys, so it needs none of the services the real ones run on.
 */
final class ScriptedOnboardingJourneys extends OnboardingJourneys {
	private final Set<Long> running = new HashSet<>();
	private boolean opens = true;

	ScriptedOnboardingJourneys() {
		super(null, null, null, null, null);
	}

	/**
	 * Puts the member in onboarding, as if a journey had started for them earlier.
	 */
	void run(long member) {
		running.add(member);
	}

	/**
	 * Makes every later start fail, as when no conversation opens.
	 */
	void openNoConversation() {
		opens = false;
	}

	@Override
	public boolean isRunning(long member) {
		return running.contains(member);
	}

	@Override
	public CompletableFuture<Boolean> start(long member, @Nullable Long initiator) {
		if (opens) running.add(member);

		return CompletableFuture.completedFuture(opens);
	}

	@Override
	public CompletableFuture<Boolean> show(long member, MessageEmbed content, List<ActionRow> components) {
		return CompletableFuture.completedFuture(running.contains(member));
	}

	@Override
	public boolean cancel(long member) {
		return running.remove(member);
	}

	@Override
	public void cancelAll() {
		running.clear();
	}
}
