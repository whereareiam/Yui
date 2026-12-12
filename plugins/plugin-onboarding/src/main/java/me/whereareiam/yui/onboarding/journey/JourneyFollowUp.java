package me.whereareiam.yui.onboarding.journey;

import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.journey.JourneyService;
import me.whereareiam.yui.api.model.journey.session.JourneyPosition;
import me.whereareiam.yui.onboarding.model.OnboardingSettings;
import me.whereareiam.yui.onboarding.service.DefaultOnboardingService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * {@code follow-up}: a member who stops answering gets a reminder after each quiet time ({@link JourneyReminders}), then
 * meets the deadline. Each counts from the member's last answer, as Yui keeps it in the journey's position, so a
 * restart does not reset the clock. Checked once a minute while the plugin runs.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JourneyFollowUp {
	private final JourneyService journeys;
	private final JourneyReminders reminders;
	private final ObjectProvider<OnboardingSettings> settings;
	private final DefaultOnboardingService onboarding;
	private final Clock clock = Clock.systemUTC();
	private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
		Thread thread = new Thread(runnable, "onboarding-follow-up");
		thread.setDaemon(true);
		return thread;
	});

	/**
	 * Starts checking, once a minute.
	 */
	public void start() {
		OnboardingSettings.FollowUp followUp = settings.getObject().getFollowUp();
		log.info("[Onboarding] Following up members who stop answering: reminders after {}, deadline {}", followUp.getReminders(),
				followUp.getDeadline().isEnabled() ? "after " + followUp.getDeadline().getAfter() : "off");
		scheduler.scheduleWithFixedDelay(this::check, 1, 1, TimeUnit.MINUTES);
	}

	@PreDestroy
	void stop() {
		scheduler.shutdownNow();
	}

	/**
	 * Follows up every running onboarding once. A failure is logged, so the next minute checks again.
	 */
	void check() {
		try {
			journeys.positions(OnboardingJourneys.ID).forEach(this::followUp);
		} catch (RuntimeException failure) {
			log.warn("[Onboarding] The follow-up could not run: {}", failure.getMessage(), failure);
		}
	}

	private void followUp(JourneyPosition position) {
		OnboardingSettings.FollowUp followUp = settings.getObject().getFollowUp();
		OnboardingSettings.Deadline deadline = followUp.getDeadline();
		long member = position.getParticipantId();
		long quiet = clock.instant().getEpochSecond() - position.getAnsweredAt().getEpochSecond();
		if (deadline.isEnabled() && quiet >= deadline.getAfter().getSeconds()) {
			if (onboarding.expire(member)) reminders.forget(member);
			return;
		}

		Instant due = deadline.isEnabled() ? position.getAnsweredAt().plusSeconds(deadline.getAfter().getSeconds()) : null;
		reminders.remind(position, quiet, followUp.getReminders(), due);
	}
}
