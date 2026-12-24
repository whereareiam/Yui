package me.whereareiam.yui.onboarding.journey;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.event.journey.JourneyStepsChangedEvent;
import me.whereareiam.yui.api.service.HomeGuild;
import me.whereareiam.yui.onboarding.journey.step.ListedSteps;
import me.whereareiam.yui.onboarding.service.AskedSteps;
import me.whereareiam.yui.onboarding.service.VerifiedMembers;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.LongPredicate;

/**
 * Asks the members verified before the steps they never saw, once, of the groups whose {@code earlier-members} says so.
 * What is offered while Yui starts is asked together once every plugin is attached, so a member meets one conversation
 * with all of it; what is offered later is asked at once.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OfferedSteps {
	private final HomeGuild home;
	private final VerifiedMembers verified;
	private final AskedSteps asked;
	private final ListedSteps listed;
	private final OnboardingJourneys journeys;
	private final Map<String, LongPredicate> waiting = new LinkedHashMap<>();
	private boolean attached;

	/**
	 * A step can be asked from now on.
	 *
	 * @param step  the step's id
	 * @param open  whether a member, by their user id, still has something to answer in it
	 */
	public void offer(@NotNull String step, @NotNull LongPredicate open) {
		synchronized (waiting) {
			waiting.put(step, open);
			if (!attached) return;
		}

		ask();
	}

	@EventListener
	public void onSteps(@NotNull JourneyStepsChangedEvent event) {
		if (!event.getJourneyId().equals(OnboardingJourneys.ID)) return;

		synchronized (waiting) {
			attached = true;
		}
		ask();
	}

	private void ask() {
		Map<String, LongPredicate> offered = new LinkedHashMap<>();
		synchronized (waiting) {
			waiting.forEach((step, open) -> {
				if (listed.isForEarlierMembers(step)) offered.put(step, open);
			});
			waiting.clear();
		}

		Guild guild = home.guild();
		if (offered.isEmpty() || guild == null) return;

		guild.loadMembers()
				.onSuccess(members -> members.stream()
						.filter(member -> !member.getUser().isBot() && verified.isVerified(member.getIdLong()))
						.filter(member -> journeys.position(member.getIdLong()).isEmpty())
						.forEach(member -> ask(member, offered)))
				.onError(error -> log.warn("[Onboarding] Could not load the members: {}", error.getMessage()));
	}

	private void ask(Member member, Map<String, LongPredicate> offered) {
		long id = member.getIdLong();
		List<String> open = offered.entrySet().stream()
				.filter(step -> !asked.wasAsked(id, step.getKey()) && step.getValue().test(id))
				.map(Map.Entry::getKey)
				.toList();
		if (open.isEmpty()) return;

		held(id, open).thenCompose(steps -> {
			if (steps.isEmpty()) return CompletableFuture.completedFuture(false);

			log.info("[Onboarding] Asking {} ({}) the steps {} once", member.getUser().getName(), id, steps);
			return journeys.start(id, null, steps);
		}).exceptionally(error -> {
			log.warn("[Onboarding] Could not ask {} the steps {}: {}", id, open, error.getMessage());
			return false;
		});
	}

	// Of the steps, those whose group is asked of the member.
	private CompletableFuture<Set<String>> held(long member, List<String> steps) {
		CompletableFuture<Set<String>> held = CompletableFuture.completedFuture(Set.of());
		for (String step : steps)
			held = held.thenCombine(listed.isAsked(step, member), (before, holds) -> holds ? with(before, step) : before);

		return held;
	}

	private static Set<String> with(Set<String> steps, String step) {
		Set<String> more = new LinkedHashSet<>(steps);
		more.add(step);

		return more;
	}
}
