package me.whereareiam.yui.api.scheduler;

import org.jetbrains.annotations.NotNull;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/**
 * Runs Yui's timed and background work: now, once at an instant, or every period. Each job has a name that its
 * failure is logged with; a job that fails is logged and the next work, and the job's next run, still happen. Time is
 * read from Yui's {@link java.time.Clock}.
 *
 * <p>A plugin gets a scheduler of its own: every job it scheduled is cancelled when the plugin stops. Work that must
 * not overlap, such as changes to the same Discord objects, goes to a {@link #serial} lane, which runs it one piece at
 * a time in the order it was asked for.</p>
 *
 * <pre>{@code
 * ScheduledJob sweep = scheduler.every("sweep the rooms", Duration.ofMinutes(5), rooms::sweep);
 * scheduler.at("open the event", event.getStart(), () -> events.open(event));
 * sweep.cancel();
 * }</pre>
 */
public interface Scheduler {
	/**
	 * Runs work as soon as it can.
	 *
	 * @param name what the work does, as its failure is logged
	 * @param work the work
	 */
	void run(@NotNull String name, @NotNull Runnable work);

	/**
	 * Runs work as soon as it can and hands on what it returns.
	 *
	 * @param name what the work does, as its failure is logged
	 * @param work the work
	 * @param <T>  what the work returns
	 * @return completes with what the work returned, or with its failure
	 */
	<T> @NotNull CompletableFuture<T> submit(@NotNull String name, @NotNull Supplier<T> work);

	/**
	 * Runs work once at an instant; an instant that passed already runs it at once.
	 *
	 * @param name what the work does
	 * @param when when it runs
	 * @param work the work
	 * @return the job, to cancel
	 */
	@NotNull ScheduledJob at(@NotNull String name, @NotNull Instant when, @NotNull Runnable work);

	/**
	 * Runs work once after a delay.
	 *
	 * @param name  what the work does
	 * @param delay how long from now
	 * @param work  the work
	 * @return the job, to cancel
	 */
	@NotNull ScheduledJob after(@NotNull String name, @NotNull Duration delay, @NotNull Runnable work);

	/**
	 * Runs work every period, the first time after one period. The period counts from the end of a run, so runs of
	 * one job never overlap.
	 *
	 * @param name   what the work does
	 * @param period how long between runs
	 * @param work   the work
	 * @return the job, to cancel
	 */
	default @NotNull ScheduledJob every(@NotNull String name, @NotNull Duration period, @NotNull Runnable work) {
		return every(name, period, period, work);
	}

	/**
	 * Runs work every period, the first time after {@code first}. The period counts from the end of a run, so runs of
	 * one job never overlap.
	 *
	 * @param name   what the work does
	 * @param first  how long until the first run; zero runs it at once
	 * @param period how long between runs
	 * @param work   the work
	 * @return the job, to cancel
	 */
	@NotNull ScheduledJob every(@NotNull String name, @NotNull Duration first, @NotNull Duration period, @NotNull Runnable work);

	/**
	 * A lane of this scheduler: what is run or scheduled on it runs one piece at a time, in the order it was asked for.
	 * Its jobs belong to this scheduler, and are cancelled with it.
	 *
	 * @param name what the lane is for, as its work is logged
	 * @return the lane
	 */
	@NotNull Scheduler serial(@NotNull String name);

	/**
	 * A scheduler of its own for one owner, such as a plugin, on this one's threads: closing it cancels every job it
	 * and its lanes scheduled, and work asked of it afterwards never runs.
	 *
	 * @param name whose scheduler it is
	 * @return the scheduler, to close when its owner stops
	 */
	@NotNull Scope scope(@NotNull String name);

	/**
	 * A scheduler that one owner closes when it stops.
	 */
	interface Scope extends Scheduler, AutoCloseable {
		/**
		 * Cancels every job of this scheduler and its lanes; work asked of it afterwards never runs, and what it
		 * submits fails.
		 */
		@Override
		void close();
	}
}
