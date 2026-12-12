package me.whereareiam.yui.common.deadline;

import me.whereareiam.yui.api.deadline.Deadline;
import me.whereareiam.yui.api.deadline.DeadlineAction;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static me.whereareiam.yui.common.deadline.DeadlineTestbed.NOON;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DefaultDeadlinesTest {
	private static final Duration HOUR = Duration.ofHours(1);

	private final DeadlineTestbed testbed = new DeadlineTestbed();
	private final DefaultDeadlines deadlines = testbed.getDeadlines();

	@Test
	void set_ItsActionRunsWhenItPassesAndItIsGone() {
		deadlines.start();
		Deadline deadline = new Deadline("rooms:idle.1", "noted", "1", NOON.plus(HOUR));
		deadlines.set(deadline);

		testbed.pass(Duration.ofMinutes(59));
		assertEquals(List.of(), testbed.getRan());

		testbed.pass(Duration.ofMinutes(1));
		assertEquals(List.of(deadline), testbed.getRan());
		assertEquals(Optional.empty(), deadlines.find("rooms:idle.1"));
		assertEquals(List.of(), testbed.getKeptDeadlines().all());
	}

	@Test
	void touch_PushesItBack() {
		deadlines.start();
		deadlines.set(new Deadline("rooms:idle.1", "noted", "1", NOON.plus(HOUR)));

		assertTrue(deadlines.touch("rooms:idle.1", NOON.plus(HOUR.multipliedBy(2))));
		testbed.pass(HOUR);
		assertEquals(List.of(), testbed.getRan());

		testbed.pass(HOUR);
		assertEquals(1, testbed.getRan().size());
		assertFalse(deadlines.touch("rooms:idle.1", NOON));
	}

	@Test
	void cancel_ItNeverRuns() {
		deadlines.start();
		deadlines.set(new Deadline("rooms:idle.1", "noted", "1", NOON.plus(HOUR)));

		assertTrue(deadlines.cancel("rooms:idle.1"));
		testbed.pass(HOUR);

		assertEquals(List.of(), testbed.getRan());
		assertFalse(deadlines.cancel("rooms:idle.1"));
	}

	@Test
	void start_OneThatPassedWhileYuiWasAway_RunsOnceAfterTheRestart() {
		deadlines.start();
		Deadline deadline = new Deadline("rooms:idle.1", "noted", "1", NOON.plus(HOUR));
		deadlines.set(deadline);

		DeadlineTestbed restarted = testbed.restarted();
		restarted.pass(HOUR.multipliedBy(2));
		assertEquals(List.of(), restarted.getRan());

		restarted.getDeadlines().start();
		restarted.getScheduler().runDue();
		assertEquals(List.of(deadline), restarted.getRan());
	}

	@Test
	void register_AnActionThatWasNotThere_RunsTheDeadlinesThatWaitedForIt() throws Exception {
		deadlines.start();
		Deadline deadline = new Deadline("rooms:idle.1", "rooms:close", "1", NOON.plus(HOUR));
		deadlines.set(deadline);
		testbed.pass(HOUR);
		assertEquals(Optional.of(deadline), deadlines.find("rooms:idle.1"));

		List<Deadline> closed = new ArrayList<>();
		AutoCloseable registered = deadlines.register("rooms:close", DeadlineAction.of("close", closed::add));
		testbed.getScheduler().runDue();

		assertEquals(List.of(deadline), closed);
		registered.close();
	}

	@Test
	void register_AnIdThatIsTakenOrNoId_IsRefused() {
		deadlines.start();

		assertThrows(IllegalArgumentException.class, () -> deadlines.register("noted", DeadlineAction.of("noted", ignored -> {
		})));
		assertThrows(IllegalArgumentException.class, () -> deadlines.register("Rooms Close", DeadlineAction.of("x", ignored -> {
		})));
	}
}
