package me.whereareiam.yui.onboarding.journey.step;

import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.conditia.Conditions;
import me.whereareiam.conditia.DeferredPlace;
import me.whereareiam.conditia.exception.ConditionException;
import me.whereareiam.conditia.result.Verdict;
import me.whereareiam.yui.api.Reloadable;
import me.whereareiam.yui.api.event.journey.JourneyStepsChangedEvent;
import me.whereareiam.yui.api.permission.PermissionParts;
import me.whereareiam.yui.api.permission.RequirementChecks;
import me.whereareiam.yui.onboarding.journey.OnboardingJourneys;
import me.whereareiam.yui.onboarding.model.ListedStep;
import me.whereareiam.yui.onboarding.model.OnboardingSettings;
import me.whereareiam.yui.onboarding.model.StepGroup;
import me.whereareiam.yui.onboarding.type.EarlierMembers;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * The steps {@code settings.yml} lists between the first and the last, which it has no say over: their order, whom each
 * is asked, and the settings of each. A step nobody listed is not asked, and neither is one no plugin brings; the log
 * names both once every plugin is attached, and again when the file is read again.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ListedSteps implements Reloadable {
	private static final Set<String> FIXED = Set.of(WelcomeStep.ID, EndStep.ID);

	private final Conditions conditions;
	private final RequirementChecks checks;
	private final ObjectProvider<OnboardingSettings> settings;
	private volatile List<Entry> entries = List.of();
	private volatile Set<String> brought = Set.of();

	/**
	 * Takes the steps as the settings list them now, in place of those before.
	 *
	 * @throws IllegalArgumentException when two groups share a name, or a step is listed twice or always asked
	 * @throws ConditionException       when a group's {@code when} names an unknown condition; the steps before stay
	 */
	public synchronized void bind() {
		List<Entry> bound = new ArrayList<>();
		Set<String> groups = new HashSet<>();
		Set<String> steps = new HashSet<>();
		try {
			for (StepGroup group : settings.getObject().getSteps().all()) {
				String path = "settings.yml: steps." + group.getGroup();
				if (!groups.add(group.getGroup())) throw new IllegalArgumentException(path + ": two groups have this name");

				DeferredPlace place = group.getWhen() == null || group.getSteps().isEmpty() ? null
						: conditions.deferredPlace(path + ".when", group.getWhen(), PermissionParts.ACTOR);
				for (ListedStep step : group.getSteps()) {
					bound.add(new Entry(group, step, place));
					if (FIXED.contains(step.getId()))
						throw new IllegalArgumentException(path + ": the step " + step.getId() + " is always asked and is not listed");
					if (!steps.add(step.getId()))
						throw new IllegalArgumentException(path + ": the step " + step.getId() + " is listed twice");
				}
			}
		} catch (IllegalArgumentException | ConditionException exception) {
			close(bound);
			throw exception;
		}

		List<Entry> before = entries;
		entries = List.copyOf(bound);
		close(before);
	}

	@Override
	public void reload() {
		bind();
		compare();
	}

	@PreDestroy
	void close() {
		close(entries);
	}

	@EventListener
	public void onSteps(@NotNull JourneyStepsChangedEvent event) {
		if (!event.getJourneyId().equals(OnboardingJourneys.ID)) return;

		brought = event.getSteps();
		compare();
	}

	/**
	 * @return the step's place in the journey: the first step, the listed ones, those nobody listed, and the last
	 */
	public int order(@NotNull String step) {
		if (step.equals(WelcomeStep.ID)) return 0;
		if (step.equals(EndStep.ID)) return Integer.MAX_VALUE;

		List<Entry> now = entries;
		for (int index = 0; index < now.size(); index++) if (now.get(index).step().getId().equals(step)) return index + 1;

		return now.size() + 1;
	}

	/**
	 * @param step   a step's id
	 * @param member the member's user id
	 * @return whether the member is asked the step: it is listed, and its group's {@code when} holds for them. A
	 * {@code when} that cannot be checked now, as when the plugin of a condition has stopped, does not hold
	 */
	public @NotNull CompletableFuture<Boolean> isAsked(@NotNull String step, long member) {
		if (FIXED.contains(step)) return CompletableFuture.completedFuture(true);

		Entry entry = find(step).orElse(null);
		if (entry == null) return CompletableFuture.completedFuture(false);
		if (entry.when() == null) return CompletableFuture.completedFuture(true);

		return checks.check(entry.when(), member).thenApply(verdict -> {
			if (verdict instanceof Verdict.Broken broken)
				log.warn("[Onboarding] Not asking {} the step {}: {} cannot be checked: {}",
						member, step, broken.path(), broken.error().getMessage());

			return verdict.passed();
		});
	}

	/**
	 * @return whether the members verified before are asked the step once
	 */
	public boolean isForEarlierMembers(@NotNull String step) {
		return find(step).filter(entry -> entry.group().getEarlierMembers() == EarlierMembers.ASK_ONCE).isPresent();
	}

	/**
	 * @return the settings written with the step; empty when there are none, or the step is not listed
	 * @throws IllegalArgumentException when they do not fit the type
	 */
	public <T> @NotNull Optional<T> settings(@NotNull String step, @NotNull Class<T> type) {
		return find(step).flatMap(entry -> entry.settings(type));
	}

	private Optional<Entry> find(String step) {
		return entries.stream().filter(entry -> entry.step().getId().equals(step)).findFirst();
	}

	private void compare() {
		Set<String> now = brought;
		if (now.isEmpty()) return;

		entries.stream().filter(entry -> !now.contains(entry.step().getId())).forEach(entry ->
				log.warn("[Onboarding] The step {} of the group {} is skipped: no running plugin brings it",
						entry.step().getId(), entry.group().getGroup()));
		now.stream().filter(step -> !FIXED.contains(step) && find(step).isEmpty()).sorted().forEach(step ->
				log.info("[Onboarding] The step {} is not asked; list it under steps in settings.yml to ask it", step));
	}

	private static void close(List<Entry> bound) {
		bound.stream().map(Entry::when).filter(Objects::nonNull).distinct().forEach(DeferredPlace::close);
	}

	/**
	 * A listed step in its group, whose {@code when} every step of the group shares; null when everyone is asked.
	 */
	private record Entry(@NotNull StepGroup group, @NotNull ListedStep step, @Nullable DeferredPlace when) {
		private <T> Optional<T> settings(Class<T> type) {
			try {
				return step.settings(type);
			} catch (IllegalArgumentException exception) {
				throw new IllegalArgumentException("settings.yml: steps." + group.getGroup() + ": " + exception.getMessage(), exception);
			}
		}
	}
}
