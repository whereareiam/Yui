package me.whereareiam.yui.common.authority.access.plan;

import me.whereareiam.conditia.model.Node;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.yui.api.authority.AccessEntry;
import me.whereareiam.yui.api.type.authority.AccessLevel;
import net.dv8tion.jda.api.Permission;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Which entries of a channel roles let members in by, the overwrite of each role, and whom the roles cover.
 */
class RoleEntriesTest {
	private static final long RUSSIAN = 30L;
	private static final long GERMAN = 31L;
	private static final long VERIFIED = 50L;

	@Test
	void anEntryOfValuesWithRoles_IsAnOverwriteForEachRole() {
		RoleEntries entries = RoleEntries.of(List.of(gated(AccessLevel.READ, null)), List.of(Optional.of(Set.of(RUSSIAN, GERMAN))));

		Overwrite read = Overwrite.of(List.of(gated(AccessLevel.READ, null))).orElseThrow();
		assertEquals(Map.of(RUSSIAN, read, GERMAN, read), entries.getOverwrites());
		assertEquals(List.of(), entries.getPerMember());
	}

	@Test
	void entriesOfOneRole_ShareItsOverwrite() {
		AccessEntry read = gated(AccessLevel.READ, null);
		AccessEntry write = gated(AccessLevel.WRITE, null);

		RoleEntries entries = RoleEntries.of(List.of(read, write), List.of(Optional.of(Set.of(VERIFIED)), Optional.of(Set.of(VERIFIED))));

		assertEquals(Map.of(VERIFIED, Overwrite.of(List.of(read, write)).orElseThrow()), entries.getOverwrites());
	}

	@Test
	void anEntryNoRoleStandsFor_IsWrittenPerMember() {
		RoleEntries entries = RoleEntries.of(List.of(gated(AccessLevel.READ, null), gated(AccessLevel.WRITE, null)),
				List.of(Optional.of(Set.of(VERIFIED)), Optional.empty()));

		assertEquals(Set.of(VERIFIED), entries.getOverwrites().keySet());
		assertEquals(List.of(1), entries.getPerMember());
	}

	@Test
	void anEntryForEveryone_IsNeitherARoleNorPerMember() {
		AccessEntry everyone = new AccessEntry(AccessLevel.READ, Requirements.none(), null, null);

		RoleEntries entries = RoleEntries.of(List.of(everyone), List.of(Optional.of(Set.of(VERIFIED))));

		assertTrue(entries.getOverwrites().isEmpty());
		assertEquals(List.of(), entries.getPerMember());
	}

	@Test
	void anEntryDenyingWhatAnotherRoleAllows_IsWrittenPerMember() {
		AccessEntry write = gated(AccessLevel.WRITE, null);
		AccessEntry quiet = gated(null, Permission.MESSAGE_SEND);

		RoleEntries entries = RoleEntries.of(List.of(write, quiet), List.of(Optional.of(Set.of(VERIFIED)), Optional.of(Set.of(RUSSIAN))));

		assertEquals(Set.of(VERIFIED), entries.getOverwrites().keySet());
		assertEquals(List.of(1), entries.getPerMember());
	}

	@Test
	void covers_AMemberHoldingARoleOfEachEntryTheyPass() {
		RoleEntries entries = RoleEntries.of(List.of(gated(AccessLevel.READ, null), gated(AccessLevel.WRITE, null)),
				List.of(Optional.of(Set.of(RUSSIAN, GERMAN)), Optional.empty()));

		assertTrue(entries.covers(List.of(0), Set.of(GERMAN)));
		assertFalse(entries.covers(List.of(0), Set.of(VERIFIED)));
		assertFalse(entries.covers(List.of(0, 1), Set.of(GERMAN)));
		assertFalse(entries.covers(List.of(), Set.of(GERMAN)));
	}

	@Test
	void none_WritesEveryEntryPerMember() {
		RoleEntries entries = RoleEntries.none(2);

		assertEquals(List.of(0, 1), entries.getPerMember());
		assertFalse(entries.covers(List.of(0), Set.of(VERIFIED)));
	}

	// An entry with requires, which roles may stand for.
	private static AccessEntry gated(@Nullable AccessLevel level, @Nullable Permission deny) {
		Node line = Node.Mapping.of("language", new Node.Scalar("ru"));

		return new AccessEntry(level, Requirements.of(new Node.Sequence(List.of(line))), null, deny == null ? null : List.of(deny));
	}
}
