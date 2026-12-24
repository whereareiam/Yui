package me.whereareiam.yui.links.onboarding;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.event.journey.JourneyStepsChangedEvent;
import me.whereareiam.yui.api.plugin.optional.WithPlugin;
import me.whereareiam.yui.api.scheduler.Scheduler;
import me.whereareiam.yui.links.source.LinkSources;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;

/**
 * Tells the server owner of accounts the step asks for that no running plugin links, such as a misspelled one, which
 * would otherwise be skipped without a word.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@WithPlugin("onboarding")
class TargetCheck {
	// The plugins that bring sources may start after the step is there.
	private static final Duration STARTED = Duration.ofMinutes(1);

	private final @NotNull AskedTargets targets;
	private final @NotNull LinkSources sources;
	private final @NotNull Scheduler scheduler;

	@EventListener
	public void onSteps(@NotNull JourneyStepsChangedEvent event) {
		if (!event.getJourneyId().equals(LinkStep.JOURNEY)) return;

		scheduler.after("links-targets", STARTED, () -> unknown().forEach(target ->
				log.warn("[Links] No running plugin links {}, which the step links in Onboarding's settings names", target)));
	}

	/**
	 * @return the accounts the step names that no running plugin links, as written
	 */
	@NotNull List<String> unknown() {
		return targets.named().stream().filter(target -> sources.find(target).isEmpty()).map(Object::toString).toList();
	}
}
