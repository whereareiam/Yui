package me.whereareiam.yui.common.authority.access;

import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.model.type.Duration;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * The one thread Authority changes Discord on, so a check of one member and a check of a whole channel never write the
 * same overwrites at once, and changes reach Discord in the order they were asked for. What fails there is logged, and
 * the next work runs.
 */
@Slf4j
@Component
public class AuthorityWorker {
	private final ScheduledExecutorService thread = Executors.newSingleThreadScheduledExecutor(work -> {
		Thread named = new Thread(work, "yui-authority");
		named.setDaemon(true);
		return named;
	});

	/**
	 * Runs work on the thread after what was asked before; a failure is logged.
	 */
	public void run(@NotNull String what, @NotNull Runnable work) {
		thread.execute(() -> guarded(what, work));
	}

	/**
	 * Runs work on the thread after what was asked before, and waits for it.
	 *
	 * @return what the work returned
	 * @throws IllegalStateException when the work failed, with its failure
	 */
	public <T> @NotNull T call(@NotNull String what, @NotNull Supplier<T> work) {
		try {
			return thread.submit(work::get).get();
		} catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException("Interrupted while waiting to " + what, exception);
		} catch (ExecutionException exception) {
			throw new IllegalStateException("Could not " + what + ": " + exception.getCause().getMessage(), exception.getCause());
		}
	}

	/**
	 * Runs work on the thread after what was asked before.
	 *
	 * @return completes with what the work returned, or with its failure
	 */
	public <T> @NotNull CompletableFuture<T> submit(@NotNull String what, @NotNull Supplier<T> work) {
		CompletableFuture<T> done = new CompletableFuture<>();
		thread.execute(() -> {
			try {
				done.complete(work.get());
			} catch (RuntimeException exception) {
				log.warn("[Authority] Could not {}: {}", what, exception.getMessage(), exception);
				done.completeExceptionally(exception);
			}
		});

		return done;
	}

	/**
	 * Runs work every period, the first time after one period.
	 *
	 * @return the schedule, to cancel
	 */
	public @NotNull ScheduledFuture<?> every(@NotNull Duration period, @NotNull String what, @NotNull Runnable work) {
		long seconds = Math.max(60, period.getSeconds());
		return thread.scheduleWithFixedDelay(() -> guarded(what, work), seconds, seconds, TimeUnit.SECONDS);
	}

	@PreDestroy
	void stop() {
		thread.shutdownNow();
	}

	private static void guarded(String what, Runnable work) {
		try {
			work.run();
		} catch (RuntimeException exception) {
			log.warn("[Authority] Could not {}: {}", what, exception.getMessage(), exception);
		}
	}
}
