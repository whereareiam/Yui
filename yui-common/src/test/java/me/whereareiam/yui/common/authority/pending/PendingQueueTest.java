package me.whereareiam.yui.common.authority.pending;

import me.whereareiam.yui.common.authority.layout.ChannelLayout;
import me.whereareiam.yui.common.authority.layout.DeclaredKey;
import me.whereareiam.yui.common.authority.role.RoleLayout;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What waits for confirmation: as the latest check found it, and announced once when it starts waiting.
 */
class PendingQueueTest {
	private static final Pending.Deletion OLD_HELP =
			new Pending.Deletion(new ChannelLayout.Leftover(DeclaredKey.channel("old-help"), 1L, "old-help"));
	private static final Pending.Take SOCIALISMUS = new Pending.Take(2L, "s-help-ru", Set.of(7L, 8L), Set.of());
	private static final Pending.RoleDeletion OLD_ROLE = new Pending.RoleDeletion(new RoleLayout.Leftover("old-team", 3L, "Old team"));

	private final List<PendingQueue.Started> announced = new ArrayList<>();
	private PendingQueue queue;

	@BeforeEach
	void setUp() {
		queue = new PendingQueue(event -> announced.add((PendingQueue.Started) event));
	}

	@Test
	void deletionsComeBeforeTakes() {
		queue.take(2L, SOCIALISMUS);
		queue.deletions(List.of(OLD_HELP));

		assertEquals(List.of(OLD_HELP, SOCIALISMUS), queue.waiting());
	}

	@Test
	void aRoleThatLeftTheFiles_WaitsAfterTheChannelsUntilItIsDecided() {
		queue.take(2L, SOCIALISMUS);
		queue.roleDeletions(List.of(OLD_ROLE));
		queue.deletions(List.of(OLD_HELP));

		assertEquals(List.of(OLD_HELP, OLD_ROLE, SOCIALISMUS), queue.waiting());
		assertTrue(queue.waits(OLD_ROLE));

		queue.forget(3L);

		assertFalse(queue.waits(OLD_ROLE));
	}

	@Test
	void aChangeThatStartsWaiting_IsAnnouncedOnce() {
		queue.deletions(List.of(OLD_HELP));
		queue.deletions(List.of(OLD_HELP));
		queue.take(2L, SOCIALISMUS);

		assertEquals(2, announced.size());
		assertEquals(List.of(OLD_HELP), announced.getFirst().getFresh());
		assertEquals(List.of(SOCIALISMUS), announced.getLast().getFresh());
		assertEquals(2, announced.getLast().getWaiting());
	}

	@Test
	void aChangeNoLongerFound_StopsWaitingAndIsAnnouncedAgainWhenItReturns() {
		queue.take(2L, SOCIALISMUS);
		queue.take(2L, null);

		assertTrue(queue.waiting().isEmpty());
		assertFalse(queue.waits(SOCIALISMUS));

		queue.take(2L, SOCIALISMUS);
		assertEquals(2, announced.size());
	}

	@Test
	void aTakeThatChanged_IsNoLongerTheOneShown() {
		queue.take(2L, SOCIALISMUS);
		queue.take(2L, new Pending.Take(2L, "s-help-ru", Set.of(7L, 8L, 9L), Set.of()));

		assertFalse(queue.waits(SOCIALISMUS));
	}

	@Test
	void forget_DropsAllOfAChannel() {
		queue.deletions(List.of(OLD_HELP));
		queue.forget(1L);

		assertTrue(queue.waiting().isEmpty());
	}
}
