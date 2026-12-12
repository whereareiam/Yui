package me.whereareiam.yui.common.scheduler;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.scheduler.ScheduledJob;
import me.whereareiam.yui.api.scheduler.Scheduler;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.function.Supplier;

/**
 * Yui's {@link Scheduler}: one timer thread hands due work to virtual threads, directly or through a lane that runs
 * it one piece at a time. The root is Yui's; a plugin's and each lane are scopes of it, which keep their jobs so that
 * closing one cancels them, and closing the root, as Yui stops, stops the threads.
 */
@Slf4j
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public final class DefaultScheduler implements Scheduler.Scope {
	private final @NotNull Threads threads;
	private final @NotNull String name;
	@Getter(AccessLevel.PACKAGE)
	private final @NotNull Executor lane;
	private final @Nullable DefaultScheduler parent;
	private final Set<TimedJob> jobs = ConcurrentHashMap.newKeySet();
	private final Set<DefaultScheduler> scopes = ConcurrentHashMap.newKeySet();
	private volatile boolean closed;

	/**
	 * @param clock what the instants of {@link #at} are read against
	 * @return Yui's scheduler, with threads of its own until it is closed
	 */
	public static @NotNull DefaultScheduler start(@NotNull Clock clock) {
		ScheduledThreadPoolExecutor timer = new ScheduledThreadPoolExecutor(1,
				Thread.ofPlatform().name("yui-scheduler").daemon().factory());
		timer.setRemoveOnCancelPolicy(true);
		ExecutorService threads = Executors.newThreadPerTaskExecutor(Thread.ofVirtual().name("yui-work-", 0).factory());

		return new DefaultScheduler(new Threads(timer, threads, clock), "yui", threads, null);
	}

	@Override
	public void run(@NotNull String name, @NotNull Runnable work) {
		if (closed) return;

		lane.execute(() -> TimedJob.guarded(name, work));
	}

	@Override
	public <T> @NotNull CompletableFuture<T> submit(@NotNull String name, @NotNull Supplier<T> work) {
		if (closed) return CompletableFuture.failedFuture(new IllegalStateException("The scheduler " + this.name + " is closed"));

		CompletableFuture<T> done = new CompletableFuture<>();
		lane.execute(() -> TimedJob.guarded(name, () -> {
			try {
				done.complete(work.get());
			} catch (RuntimeException failure) {
				done.completeExceptionally(failure);
				throw failure;
			}
		}));

		return done;
	}

	@Override
	public @NotNull ScheduledJob at(@NotNull String name, @NotNull Instant when, @NotNull Runnable work) {
		return after(name, Duration.between(threads.clock().instant(), when), work);
	}

	@Override
	public @NotNull ScheduledJob after(@NotNull String name, @NotNull Duration delay, @NotNull Runnable work) {
		return timed(new TimedJob(name, work, null, this), delay);
	}

	@Override
	public @NotNull ScheduledJob every(@NotNull String name, @NotNull Duration first, @NotNull Duration period, @NotNull Runnable work) {
		if (period.isNegative() || period.isZero()) throw new IllegalArgumentException("The period of " + name + " is not positive");

		return timed(new TimedJob(name, work, period, this), first);
	}

	@Override
	public @NotNull Scheduler serial(@NotNull String name) {
		return child(name, new SerialLane(threads.workers()));
	}

	@Override
	public @NotNull Scope scope(@NotNull String name) {
		return child(name, lane);
	}

	@Override
	public void close() {
		if (closed) return;

		closed = true;
		List.copyOf(jobs).forEach(TimedJob::cancel);
		List.copyOf(scopes).forEach(DefaultScheduler::close);
		log.debug("[Scheduler] Closed {}", name);
		if (parent != null) {
			parent.scopes.remove(this);
			return;
		}

		threads.timer().shutdownNow();
		threads.workers().shutdownNow();
	}

	/**
	 * @return the timer every scope of this scheduler shares
	 */
	@NotNull ScheduledExecutorService getTimer() {
		return threads.timer();
	}

	/**
	 * A job ran its last time or was cancelled: it is no longer this scheduler's.
	 */
	void ended(@NotNull TimedJob job) {
		jobs.remove(job);
	}

	private ScheduledJob timed(TimedJob job, Duration delay) {
		if (closed) {
			job.cancel();
			return job;
		}

		jobs.add(job);
		job.time(delay);

		return job;
	}

	private DefaultScheduler child(String name, Executor lane) {
		DefaultScheduler child = new DefaultScheduler(threads, this.name + "/" + name, lane, this);
		if (closed) child.closed = true;
		else scopes.add(child);

		return child;
	}

	/**
	 * The threads and the clock every scope of one root shares.
	 */
	private record Threads(@NotNull ScheduledExecutorService timer, @NotNull ExecutorService workers, @NotNull Clock clock) {
	}
}
