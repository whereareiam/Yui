package me.whereareiam.yui.common.scheduler;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.scheduler.ScheduledJob;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * One job of a scheduler: the timer hands it to its scheduler's lane when it is due, and a job every period is timed
 * again once a run ended, so its runs never overlap. A failure is logged; the job runs again at its next time.
 */
@Slf4j
@RequiredArgsConstructor
final class TimedJob implements ScheduledJob {
	@Getter
	private final @NotNull String name;
	private final @NotNull Runnable work;
	private final @Nullable Duration period;
	private final @NotNull DefaultScheduler owner;
	private @Nullable ScheduledFuture<?> next;
	private boolean done;

	synchronized void time(@NotNull Duration delay) {
		if (done) return;

		next = owner.getTimer().schedule(() -> owner.getLane().execute(this::fire), Math.max(0, delay.toMillis()), TimeUnit.MILLISECONDS);
	}

	@Override
	public void cancel() {
		synchronized (this) {
			if (done) return;

			done = true;
			if (next != null) next.cancel(false);
		}

		owner.ended(this);
	}

	@Override
	public synchronized boolean isDone() {
		return done;
	}

	private void fire() {
		synchronized (this) {
			if (done) return;
		}

		guarded(name, work);
		if (period != null) time(period);
		else cancel();
	}

	/**
	 * Runs work; what it throws is logged, so the thread and the job carry on.
	 */
	static void guarded(@NotNull String name, @NotNull Runnable work) {
		try {
			work.run();
		} catch (RuntimeException failure) {
			log.warn("[Scheduler] Could not {}: {}", name, failure.getMessage(), failure);
		}
	}
}
