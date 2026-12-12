package me.whereareiam.yui.api.scheduler;

import org.jetbrains.annotations.NotNull;

/**
 * A job of a {@link Scheduler}, once or every period, until it is cancelled.
 */
public interface ScheduledJob {
	/**
	 * @return what the job does, as its failure is logged
	 */
	@NotNull String getName();

	/**
	 * Cancels the job: it does not run again. A run that started already finishes.
	 */
	void cancel();

	/**
	 * @return whether it was cancelled, or was a job once that ran
	 */
	boolean isDone();
}
