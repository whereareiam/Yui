package me.whereareiam.yui.common.authority.access;

import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.api.scheduler.ScheduledJob;
import me.whereareiam.yui.api.scheduler.Scheduler;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Supplier;

/**
 * The one lane Authority changes Discord on, a {@link Scheduler#serial} lane, so a check of one member and a check of
 * a whole channel never write the same overwrites at once, and changes reach Discord in the order they were asked for.
 * What fails there is logged, and the next work runs.
 */
@Component
public class AuthorityWorker {
	private final @NotNull Scheduler lane;

	/**
	 * @param scheduler Yui's scheduler, whose lane {@code authority} this takes
	 */
	public AuthorityWorker(@NotNull Scheduler scheduler) {
		this.lane = scheduler.serial("authority");
	}

	/**
	 * Runs work on the lane after what was asked before; a failure is logged.
	 */
	public void run(@NotNull String what, @NotNull Runnable work) {
		lane.run(what, work);
	}

	/**
	 * Runs work on the lane after what was asked before, and waits for it.
	 *
	 * @return what the work returned
	 * @throws IllegalStateException when the work failed, with its failure
	 */
	public <T> @NotNull T call(@NotNull String what, @NotNull Supplier<T> work) {
		try {
			return lane.submit(what, work).join();
		} catch (CompletionException exception) {
			throw new IllegalStateException("Could not " + what + ": " + exception.getCause().getMessage(), exception.getCause());
		}
	}

	/**
	 * Runs work on the lane after what was asked before.
	 *
	 * @return completes with what the work returned, or with its failure
	 */
	public <T> @NotNull CompletableFuture<T> submit(@NotNull String what, @NotNull Supplier<T> work) {
		return lane.submit(what, work);
	}

	/**
	 * Runs work every period, at least a minute, the first time after one period.
	 *
	 * @return the job, to cancel
	 */
	public @NotNull ScheduledJob every(@NotNull Duration period, @NotNull String what, @NotNull Runnable work) {
		java.time.Duration every = java.time.Duration.ofSeconds(Math.max(60, period.getSeconds()));

		return lane.every(what, every, work);
	}
}
