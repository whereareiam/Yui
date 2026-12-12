package me.whereareiam.yui.common.scheduler;

import me.whereareiam.yui.api.scheduler.ScheduledJob;
import me.whereareiam.yui.api.scheduler.Scheduler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.threeten.extra.MutableClock;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DefaultSchedulerTest {
	private static final Duration SHORT = Duration.ofMillis(20);
	private static final long WAIT = 5;

	// A day ahead of the system's time: a job timed by the system's time instead would wait a day.
	private final MutableClock clock = MutableClock.of(Instant.now().plus(Duration.ofDays(1)), ZoneOffset.UTC);
	private final DefaultScheduler scheduler = DefaultScheduler.start(clock);

	@AfterEach
	void tearDown() {
		scheduler.close();
	}

	@Test
	void at_AnInstantByTheClock_RunsOnceThen() {
		Scheduler lane = scheduler.serial("lane");
		AtomicInteger runs = new AtomicInteger();
		ScheduledJob job = lane.at("ring", clock.instant().plus(SHORT), runs::incrementAndGet);
		CompletableFuture<Void> after = new CompletableFuture<>();
		lane.after("after the ring", SHORT.multipliedBy(2), () -> after.complete(null));

		after.orTimeout(WAIT, TimeUnit.SECONDS).join();
		assertEquals(1, runs.get());
		assertTrue(job.isDone());
	}

	@Test
	void every_AFailingRun_IsLoggedAndTheJobRunsAgain() throws InterruptedException {
		CountDownLatch runs = new CountDownLatch(3);
		ScheduledJob job = scheduler.every("fail", Duration.ZERO, SHORT, () -> {
			runs.countDown();
			throw new IllegalStateException("broken");
		});

		assertTrue(runs.await(WAIT, TimeUnit.SECONDS));
		assertFalse(job.isDone());
	}

	@Test
	void run_AfterAFailure_TheNextWorkRuns() throws InterruptedException {
		Scheduler lane = scheduler.serial("lane");
		CountDownLatch ran = new CountDownLatch(1);
		lane.run("fail", () -> {
			throw new IllegalStateException("broken");
		});
		lane.run("next", ran::countDown);

		assertTrue(ran.await(WAIT, TimeUnit.SECONDS));
	}

	@Test
	void serial_RunsItsWorkOneAtATimeInOrder() {
		Scheduler lane = scheduler.serial("lane");
		List<Integer> order = new CopyOnWriteArrayList<>();
		AtomicInteger running = new AtomicInteger();
		AtomicInteger overlapped = new AtomicInteger();
		for (int index = 0; index < 50; index++) {
			int number = index;
			lane.run("work " + number, () -> {
				if (running.incrementAndGet() > 1) overlapped.incrementAndGet();
				order.add(number);
				running.decrementAndGet();
			});
		}

		lane.submit("wait", () -> null).join();
		assertEquals(0, overlapped.get());
		assertEquals(IntStream.range(0, 50).boxed().toList(), order);
	}

	@Test
	void submit_HandsOnTheResultOrTheFailure() {
		assertEquals(7, scheduler.submit("seven", () -> 7).join());

		CompletableFuture<Object> failed = scheduler.submit("fail", () -> {
			throw new IllegalStateException("broken");
		});
		CompletionException thrown = assertThrows(CompletionException.class, failed::join);
		assertEquals("broken", thrown.getCause().getMessage());
	}

	@Test
	void close_OfAScope_CancelsItsJobsAndThoseOfItsLanes() {
		Scheduler.Scope plugin = scheduler.scope("plugin");
		ScheduledJob own = plugin.after("later", Duration.ofHours(1), () -> {
		});
		ScheduledJob laned = plugin.serial("lane").every("often", Duration.ofHours(1), () -> {
		});
		ScheduledJob yui = scheduler.after("later", Duration.ofHours(1), () -> {
		});

		plugin.close();

		assertTrue(own.isDone());
		assertTrue(laned.isDone());
		assertFalse(yui.isDone());
		assertTrue(plugin.after("again", SHORT, () -> {
		}).isDone());
	}

	@Test
	void cancel_BeforeItsTime_ItNeverRuns() {
		Scheduler lane = scheduler.serial("lane");
		AtomicInteger runs = new AtomicInteger();
		ScheduledJob job = lane.after("never", SHORT, runs::incrementAndGet);
		CompletableFuture<Void> after = new CompletableFuture<>();
		lane.after("after it", SHORT.multipliedBy(2), () -> after.complete(null));

		job.cancel();
		after.orTimeout(WAIT, TimeUnit.SECONDS).join();

		assertEquals(0, runs.get());
		assertTrue(job.isDone());
	}
}
