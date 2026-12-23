package me.whereareiam.yui.api.scheduler;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/**
 * A {@link Scheduler} for tests, without threads: work to run now runs at once, on the caller's thread, and timed jobs
 * run when the test calls {@link #runDue}, once the clock it was given reached their time. A failure is thrown to the
 * test, not logged; that of {@link #submit} is in the future it returns, as Yui's own has it.
 *
 * <pre>{@code
 * MutableClock clock = MutableClock.of(NOON, ZoneOffset.UTC);
 * ManualScheduler scheduler = new ManualScheduler(clock);
 * scheduler.after("close", Duration.ofMinutes(5), closed::set);
 * clock.add(Duration.ofMinutes(5));
 * scheduler.runDue();
 * }</pre>
 */
public final class ManualScheduler implements Scheduler.Scope {
	private final @NotNull Clock clock;
	private final List<Job> jobs = new ArrayList<>();

	/**
	 * @param clock what the jobs' times are read against; the test moves it
	 */
	public ManualScheduler(@NotNull Clock clock) {
		this.clock = clock;
	}

	/**
	 * Runs every job whose time came, the earliest first, and again those every period whose next time came too.
	 */
	public void runDue() {
		Job next = next();
		while (next != null) {
			next.fire();
			next = next();
		}
	}

	/**
	 * @return the jobs that wait, by name
	 */
	public @NotNull List<String> waiting() {
		return jobs.stream().filter(job -> !job.isDone()).map(Job::getName).toList();
	}

	@Override
	public void run(@NotNull String name, @NotNull Runnable work) {
		work.run();
	}

	@Override
	public <T> @NotNull CompletableFuture<T> submit(@NotNull String name, @NotNull Supplier<T> work) {
		try {
			return CompletableFuture.completedFuture(work.get());
		} catch (RuntimeException failure) {
			return CompletableFuture.failedFuture(failure);
		}
	}

	@Override
	public @NotNull ScheduledJob at(@NotNull String name, @NotNull Instant when, @NotNull Runnable work) {
		return add(new Job(name, work, when, null));
	}

	@Override
	public @NotNull ScheduledJob after(@NotNull String name, @NotNull Duration delay, @NotNull Runnable work) {
		return add(new Job(name, work, clock.instant().plus(delay), null));
	}

	@Override
	public @NotNull ScheduledJob every(@NotNull String name, @NotNull Duration first, @NotNull Duration period, @NotNull Runnable work) {
		return add(new Job(name, work, clock.instant().plus(first), period));
	}

	@Override
	public @NotNull Scheduler serial(@NotNull String name) {
		return this;
	}

	@Override
	public @NotNull Scope scope(@NotNull String name) {
		return this;
	}

	@Override
	public void close() {
		List.copyOf(jobs).forEach(Job::cancel);
	}

	private Job add(Job job) {
		jobs.add(job);

		return job;
	}

	private @Nullable Job next() {
		Instant now = clock.instant();

		return jobs.stream()
				.filter(job -> !job.isDone() && !job.due.isAfter(now))
				.min(Comparator.comparing(job -> job.due))
				.orElse(null);
	}

	private final class Job implements ScheduledJob {
		private final @NotNull String name;
		private final @NotNull Runnable work;
		private final @Nullable Duration period;
		private @NotNull Instant due;
		private boolean done;

		private Job(@NotNull String name, @NotNull Runnable work, @NotNull Instant due, @Nullable Duration period) {
			this.name = name;
			this.work = work;
			this.due = due;
			this.period = period;
		}

		@Override
		public @NotNull String getName() {
			return name;
		}

		@Override
		public void cancel() {
			done = true;
			jobs.remove(this);
		}

		@Override
		public boolean isDone() {
			return done;
		}

		private void fire() {
			if (period == null) cancel();
			else due = clock.instant().plus(period);

			work.run();
		}
	}
}
