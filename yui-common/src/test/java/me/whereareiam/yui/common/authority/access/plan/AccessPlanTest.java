package me.whereareiam.yui.common.authority.access.plan;

import me.whereareiam.conditia.model.Node;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.yui.api.authority.AccessEntry;
import me.whereareiam.yui.api.authority.type.AccessLevel;
import net.dv8tion.jda.api.Permission;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What one check of a channel writes, takes and holds back, of members and of roles.
 */
class AccessPlanTest {
	private static final Overwrite READ = Overwrite.of(List.of(entry(AccessLevel.READ))).orElseThrow();
	private static final Overwrite WRITE = Overwrite.of(List.of(entry(AccessLevel.WRITE))).orElseThrow();
	private static final long VERIFIED = 50L;
	private static final RoleEntries BY_VERIFIED = RoleEntries.of(List.of(verified(AccessLevel.READ)),
			List.of(Optional.of(List.of(Set.of(VERIFIED)))));

	@Test
	void aMemberWhoPassesAndHasNoOverwrite_GetsOne() {
		AccessPlan plan = AccessPlan.of(members(Map.of(1L, READ)), present(Map.of(), Set.of()), 10, Set.of());

		assertEquals(Map.of(1L, READ), plan.getMembers().getWrites());
		assertTrue(plan.getMembers().getTakes().isEmpty());
	}

	@Test
	void anOverwriteYuiWroteThatMatches_IsLeftAlone() {
		AccessPlan plan = AccessPlan.of(members(Map.of(1L, READ)), present(Map.of(1L, READ), Set.of(1L)), 10, Set.of());

		assertTrue(plan.isEmpty());
	}

	@Test
	void anOverwriteYuiWroteThatDiffers_IsWrittenAgain() {
		AccessPlan plan = AccessPlan.of(members(Map.of(1L, WRITE)), present(Map.of(1L, READ), Set.of(1L)), 10, Set.of());

		assertEquals(Map.of(1L, WRITE), plan.getMembers().getWrites());
	}

	@Test
	void anOverwriteYuiDidNotWrite_IsNeverTouched() {
		AccessPlan plan = AccessPlan.of(members(Map.of(1L, WRITE)), present(Map.of(1L, READ, 2L, READ), Set.of()), 10, Set.of());

		assertTrue(plan.isEmpty());
	}

	@Test
	void aMemberWhoNoLongerPasses_LosesTheOverwriteYuiWrote() {
		AccessPlan plan = AccessPlan.of(members(Map.of()), present(Map.of(1L, READ), Set.of(1L)), 10, Set.of());

		assertEquals(Set.of(1L), plan.getMembers().getTakes());
		assertTrue(plan.getHeld().isEmpty());
	}

	@Test
	void moreTakesThanAllowed_Wait() {
		AccessPlan plan = AccessPlan.of(members(Map.of(4L, READ)), present(Map.of(), Set.of(1L, 2L, 3L)), 2, Set.of());

		assertTrue(plan.getMembers().getTakes().isEmpty());
		assertEquals(Set.of(1L, 2L, 3L), plan.getHeld());
		assertEquals(Map.of(4L, READ), plan.getMembers().getWrites());
	}

	@Test
	void confirmedTakes_NeverWait() {
		AccessPlan plan = AccessPlan.of(members(Map.of()), present(Map.of(), Set.of(1L, 2L, 3L)), 2, Set.of(1L, 2L, 3L));

		assertEquals(Set.of(1L, 2L, 3L), plan.getMembers().getTakes());
		assertTrue(plan.getHeld().isEmpty());
	}

	@Test
	void anEntryRolesStandFor_IsTheRolesOverwrite() {
		Wanted wanted = new Wanted(Map.of(), Set.of(1L), BY_VERIFIED, true);

		AccessPlan plan = AccessPlan.of(wanted, present(Map.of(), Set.of()), 10, Set.of());

		assertEquals(Map.of(VERIFIED, READ), plan.getRoles().getWrites());
		assertTrue(plan.getMembers().isEmpty());
	}

	@Test
	void aRoleOverwriteYuiWroteThatMatches_IsLeftAlone() {
		Wanted wanted = new Wanted(Map.of(), Set.of(), BY_VERIFIED, true);
		Present present = new Present(Map.of(), Set.of(), Map.of(VERIFIED, READ), Set.of(VERIFIED), Map.of());

		assertTrue(AccessPlan.of(wanted, present, 10, Set.of()).isEmpty());
	}

	@Test
	void aRoleOverwriteYuiDidNotWrite_BecomesYuis() {
		Wanted wanted = new Wanted(Map.of(), Set.of(), BY_VERIFIED, true);
		Present present = new Present(Map.of(), Set.of(), Map.of(VERIFIED, READ), Set.of(), Map.of());

		assertEquals(Map.of(VERIFIED, READ), AccessPlan.of(wanted, present, 10, Set.of()).getRoles().getWrites());
	}

	@Test
	void membersTheRolesCover_LoseTheOverwriteYuiWroteWithoutWaiting() {
		Wanted wanted = new Wanted(Map.of(), Set.of(1L, 2L, 3L), BY_VERIFIED, true);

		AccessPlan plan = AccessPlan.of(wanted, present(Map.of(1L, READ, 2L, READ, 3L, READ), Set.of(1L, 2L, 3L)), 0, Set.of());

		assertEquals(Set.of(1L, 2L, 3L), plan.getMembers().getTakes());
		assertTrue(plan.getHeld().isEmpty());
		assertEquals(Map.of(VERIFIED, READ), plan.getRoles().getWrites());
	}

	@Test
	void aRoleTheEntriesNoLongerAskFor_IsTakenByAWholeCheckAlone() {
		Present present = new Present(Map.of(), Set.of(), Map.of(VERIFIED, READ), Set.of(VERIFIED), Map.of(VERIFIED, Set.of(1L)));

		assertEquals(Set.of(VERIFIED), AccessPlan.of(members(Map.of(1L, READ)), present, 10, Set.of()).getRoles().getTakes());
		Wanted member = new Wanted(Map.of(1L, READ), Set.of(), RoleEntries.none(1), false);
		assertTrue(AccessPlan.of(member, present, 10, Set.of()).getRoles().getTakes().isEmpty());
	}

	@Test
	void takingARoleFromMoreHoldersThanAllowed_Waits() {
		Present present = new Present(Map.of(), Set.of(), Map.of(VERIFIED, READ), Set.of(VERIFIED), Map.of(VERIFIED, Set.of(1L, 2L, 3L)));

		AccessPlan plan = AccessPlan.of(members(Map.of(1L, READ)), present, 1, Set.of());

		assertTrue(plan.getRoles().getTakes().isEmpty());
		assertEquals(Set.of(VERIFIED), plan.getHeldRoles());
		assertEquals(Set.of(2L, 3L), plan.getHeld());

		AccessPlan confirmed = AccessPlan.of(members(Map.of(1L, READ)), present, 1, Set.of(2L, 3L));
		assertEquals(Set.of(VERIFIED), confirmed.getRoles().getTakes());
	}

	@Test
	void aPlanPastDiscordsLimit_DoesNotFit() {
		Map<Long, Overwrite> many = LongStream.rangeClosed(1, 99).boxed().collect(Collectors.toMap(Function.identity(), member -> READ));

		AccessPlan plan = AccessPlan.of(members(many), present(Map.of(), Set.of()), 10, Set.of());

		assertEquals(99, plan.getGrowth());
		assertTrue(plan.fits(1));
		assertFalse(plan.fits(2));
	}

	@Test
	void takes_MakeRoomForWrites() {
		Wanted wanted = new Wanted(Map.of(), Set.of(1L, 2L), BY_VERIFIED, true);

		AccessPlan plan = AccessPlan.of(wanted, present(Map.of(1L, READ, 2L, READ), Set.of(1L, 2L)), 10, Set.of());

		assertEquals(-1, plan.getGrowth());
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

	// A whole check whose entries no role stands for.
	private static Wanted members(Map<Long, Overwrite> members) {
		return new Wanted(members, Set.of(), RoleEntries.none(1), true);
	}

	// A channel with members' overwrites and no role's.
	private static Present present(Map<Long, Overwrite> members, Set<Long> written) {
		return new Present(members, written, Map.of(), Set.of(), Map.of());
	}

	private static AccessEntry entry(AccessLevel level) {
		return new AccessEntry(level, Requirements.none(), null, null);
	}

	// An entry for verified members.
	private static AccessEntry verified(AccessLevel level) {
		Node verified = Node.Mapping.of("onboarding:verified", new Node.Scalar("true"));

		return new AccessEntry(level, Requirements.of(new Node.Sequence(List.of(verified))), null, null);
	}
}
