package me.whereareiam.yui.common.authority.access;

import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.yui.api.authority.AccessEntry;
import me.whereareiam.yui.api.type.authority.AccessLevel;
import net.dv8tion.jda.api.Permission;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What one check of a channel writes, takes and holds back.
 */
class AccessPlanTest {
	private static final Overwrite READ = Overwrite.of(List.of(entry(AccessLevel.READ))).orElseThrow();
	private static final Overwrite WRITE = Overwrite.of(List.of(entry(AccessLevel.WRITE))).orElseThrow();

	@Test
	void aMemberWhoPassesAndHasNoOverwrite_GetsOne() {
		AccessPlan plan = AccessPlan.of(Map.of(1L, READ), Map.of(), Set.of(), 10, Set.of());

		assertEquals(Map.of(1L, READ), plan.getWrites());
		assertTrue(plan.getTakes().isEmpty());
	}

	@Test
	void anOverwriteYuiWroteThatMatches_IsLeftAlone() {
		AccessPlan plan = AccessPlan.of(Map.of(1L, READ), Map.of(1L, READ), Set.of(1L), 10, Set.of());

		assertTrue(plan.isEmpty());
	}

	@Test
	void anOverwriteYuiWroteThatDiffers_IsWrittenAgain() {
		AccessPlan plan = AccessPlan.of(Map.of(1L, WRITE), Map.of(1L, READ), Set.of(1L), 10, Set.of());

		assertEquals(Map.of(1L, WRITE), plan.getWrites());
	}

	@Test
	void anOverwriteYuiDidNotWrite_IsNeverTouched() {
		AccessPlan plan = AccessPlan.of(Map.of(1L, WRITE), Map.of(1L, READ, 2L, READ), Set.of(), 10, Set.of());

		assertTrue(plan.isEmpty());
	}

	@Test
	void aMemberWhoNoLongerPasses_LosesTheOverwriteYuiWrote() {
		AccessPlan plan = AccessPlan.of(Map.of(), Map.of(1L, READ), Set.of(1L), 10, Set.of());

		assertEquals(Set.of(1L), plan.getTakes());
		assertTrue(plan.getHeld().isEmpty());
	}

	@Test
	void moreTakesThanAllowed_Wait() {
		AccessPlan plan = AccessPlan.of(Map.of(4L, READ), Map.of(), Set.of(1L, 2L, 3L), 2, Set.of());

		assertTrue(plan.getTakes().isEmpty());
		assertEquals(Set.of(1L, 2L, 3L), plan.getHeld());
		assertEquals(Map.of(4L, READ), plan.getWrites());
	}

	@Test
	void confirmedTakes_NeverWait() {
		AccessPlan plan = AccessPlan.of(Map.of(), Map.of(), Set.of(1L, 2L, 3L), 2, Set.of(1L, 2L, 3L));

		assertEquals(Set.of(1L, 2L, 3L), plan.getTakes());
		assertTrue(plan.getHeld().isEmpty());
	}

	@Test
	void overwrites_AddWhatEntriesAllowAndDenyWins() {
		AccessEntry write = entry(AccessLevel.WRITE);
		AccessEntry noFiles = new AccessEntry(null, Requirements.none(),
				List.of(Permission.MESSAGE_MANAGE), List.of(Permission.MESSAGE_ATTACH_FILES));

		Overwrite overwrite = Overwrite.of(List.of(write, noFiles)).orElseThrow();

		assertTrue(overwrite.getAllow().contains(Permission.MESSAGE_SEND));
		assertTrue(overwrite.getAllow().contains(Permission.MESSAGE_MANAGE));
		assertTrue(overwrite.getDeny().contains(Permission.MESSAGE_ATTACH_FILES));
		assertFalse(overwrite.getAllow().contains(Permission.MESSAGE_ATTACH_FILES));
		assertTrue(Overwrite.of(List.of()).isEmpty());
	}

	private static AccessEntry entry(AccessLevel level) {
		return new AccessEntry(level, Requirements.none(), null, null);
	}
}
