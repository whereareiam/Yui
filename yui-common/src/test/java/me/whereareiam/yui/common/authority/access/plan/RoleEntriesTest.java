package me.whereareiam.yui.common.authority.access.plan;

import me.whereareiam.conditia.model.Node;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.yui.api.authority.AccessEntry;
import me.whereareiam.yui.api.type.authority.AccessLevel;
import net.dv8tion.jda.api.Permission;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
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
		RoleEntries entries = RoleEntries.of(List.of(gated(AccessLevel.READ, null)),
				List.of(Optional.of(List.of(Set.of(RUSSIAN, GERMAN)))));

		Overwrite read = Overwrite.of(List.of(gated(AccessLevel.READ, null))).orElseThrow();
		assertEquals(Map.of(RUSSIAN, read, GERMAN, read), entries.getOverwrites());
		assertEquals(List.of(), entries.getPerMember());
	}

	@Test
	void entriesOfOneRole_ShareItsOverwrite() {
		AccessEntry read = gated(AccessLevel.READ, null);
		AccessEntry write = gated(AccessLevel.WRITE, null);

		RoleEntries entries = RoleEntries.of(List.of(read, write),
				List.of(Optional.of(List.of(Set.of(VERIFIED))), Optional.of(List.of(Set.of(VERIFIED)))));

		assertEquals(Map.of(VERIFIED, Overwrite.of(List.of(read, write)).orElseThrow()), entries.getOverwrites());
	}

	@Test
	void anEntryNoRoleStandsFor_IsWrittenPerMember() {
		RoleEntries entries = RoleEntries.of(List.of(gated(AccessLevel.READ, null), gated(AccessLevel.WRITE, null)),
				List.of(Optional.of(List.of(Set.of(VERIFIED))), Optional.empty()));

		assertEquals(Set.of(VERIFIED), entries.getOverwrites().keySet());
		assertEquals(List.of(1), entries.getPerMember());
	}

	@Test
	void anEntryForEveryone_IsNeitherARoleNorPerMember() {
		AccessEntry everyone = new AccessEntry(AccessLevel.READ, Requirements.none(), null, null);

		RoleEntries entries = RoleEntries.of(List.of(everyone), List.of(Optional.of(List.of(Set.of(VERIFIED)))));

		assertTrue(entries.getOverwrites().isEmpty());
		assertEquals(List.of(), entries.getPerMember());
	}

	@Test
	void anEntryDenyingWhatAnotherRoleAllows_IsWrittenPerMember() {
		AccessEntry write = gated(AccessLevel.WRITE, null);
		AccessEntry quiet = gated(null, Permission.MESSAGE_SEND);

		RoleEntries entries = RoleEntries.of(List.of(write, quiet),
				List.of(Optional.of(List.of(Set.of(VERIFIED))), Optional.of(List.of(Set.of(RUSSIAN)))));

		assertEquals(Set.of(VERIFIED), entries.getOverwrites().keySet());
		assertEquals(List.of(1), entries.getPerMember());
	}

	@Test
	void covers_AMemberHoldingARoleOfEachEntryTheyPass() {
		RoleEntries entries = RoleEntries.of(List.of(gated(AccessLevel.READ, null), gated(AccessLevel.WRITE, null)),
				List.of(Optional.of(List.of(Set.of(RUSSIAN, GERMAN))), Optional.empty()));

		assertTrue(entries.covers(List.of(0), Set.of(GERMAN)));
		assertFalse(entries.covers(List.of(0), Set.of(VERIFIED)));
		assertFalse(entries.covers(List.of(0, 1), Set.of(GERMAN)));
		assertFalse(entries.covers(List.of(), Set.of(GERMAN)));
	}

	@Test
	void anEntryOfTwoConditions_IsLaidOverTheEntryOfOne_AsTheTruthTableSays() {
		RoleEntries entries = RoleEntries.of(List.of(gated(AccessLevel.READ, null), gated(AccessLevel.WRITE, null)), russianThenVerified());

		assertEquals(List.of(), entries.getPerMember());
		assertEquals(Set.of(), seen(entries, Set.of(VERIFIED)));
		assertEquals(AccessLevel.READ.getPermissions(), seen(entries, Set.of(RUSSIAN)));
		assertEquals(AccessLevel.WRITE.getPermissions(), seen(entries, Set.of(RUSSIAN, VERIFIED)));
		assertFalse(entries.getOverwrites().get(VERIFIED).getAllow().contains(Permission.VIEW_CHANNEL));
	}

	@Test
	void aLayer_CoversOnlyAMemberHoldingARoleOfEachCondition() {
		RoleEntries entries = RoleEntries.of(List.of(gated(AccessLevel.READ, null), gated(AccessLevel.WRITE, null)), russianThenVerified());

		assertTrue(entries.covers(List.of(0, 1), Set.of(RUSSIAN, VERIFIED)));
		assertFalse(entries.covers(List.of(0, 1), Set.of(RUSSIAN)));
		assertTrue(entries.covers(List.of(0), Set.of(RUSSIAN)));
	}

	@Test
	void aVoiceLayer_NeverConnects() {
		RoleEntries entries = RoleEntries.of(List.of(gated(AccessLevel.READ, null), gated(AccessLevel.VOICE, null)), russianThenVerified());

		Set<Permission> layer = entries.getOverwrites().get(VERIFIED).getAllow();
		assertFalse(layer.contains(Permission.VOICE_CONNECT));
		assertTrue(layer.contains(Permission.VOICE_SPEAK));
		assertEquals(Set.of(), seen(entries, Set.of(VERIFIED)));
	}

	@Test
	void anEntryForEveryoneThatSeesTheChannel_KeepsTheEntryPerMember() {
		AccessEntry everyone = new AccessEntry(AccessLevel.READ, Requirements.none(), null, null);

		RoleEntries entries = RoleEntries.of(List.of(gated(AccessLevel.READ, null), gated(AccessLevel.WRITE, null), everyone),
				List.of(Optional.of(List.of(Set.of(RUSSIAN))), Optional.of(List.of(Set.of(RUSSIAN), Set.of(VERIFIED))), Optional.empty()));

		assertEquals(List.of(1), entries.getPerMember());
		assertFalse(entries.getOverwrites().containsKey(VERIFIED));
	}

	@Test
	void anotherEntrySeeingTheChannelWithLess_KeepsTheEntryPerMember() {
		RoleEntries entries = RoleEntries.of(
				List.of(gated(AccessLevel.READ, null), gated(AccessLevel.WRITE, null), gated(AccessLevel.READ, null)),
				List.of(Optional.of(List.of(Set.of(RUSSIAN))), Optional.of(List.of(Set.of(RUSSIAN), Set.of(VERIFIED))),
						Optional.of(List.of(Set.of(GERMAN)))));

		assertEquals(List.of(1), entries.getPerMember());
	}

	@Test
	void anEntryOfThreeConditions_OrAConditionWithoutRoles_StaysPerMember() {
		RoleEntries three = RoleEntries.of(List.of(gated(AccessLevel.READ, null), gated(AccessLevel.WRITE, null)),
				List.of(Optional.of(List.of(Set.of(RUSSIAN))), Optional.of(List.of(Set.of(RUSSIAN), Set.of(VERIFIED), Set.of(GERMAN)))));
		RoleEntries without = RoleEntries.of(List.of(gated(AccessLevel.READ, null), gated(AccessLevel.WRITE, null)),
				List.of(Optional.of(List.of(Set.of(RUSSIAN))), Optional.empty()));

		assertEquals(List.of(1), three.getPerMember());
		assertEquals(List.of(1), without.getPerMember());
	}

	@Test
	void anEntryThatDenies_StaysPerMember() {
		AccessEntry quietWriter = new AccessEntry(AccessLevel.WRITE, gated(null, null).getRequires(), null,
				List.of(Permission.MESSAGE_ATTACH_FILES));

		RoleEntries entries = RoleEntries.of(List.of(gated(AccessLevel.READ, null), quietWriter), russianThenVerified());

		assertEquals(List.of(1), entries.getPerMember());
	}

	@Test
	void none_WritesEveryEntryPerMember() {
		RoleEntries entries = RoleEntries.none(2);

		assertEquals(List.of(0, 1), entries.getPerMember());
		assertFalse(entries.covers(List.of(0), Set.of(VERIFIED)));
	}

	// Reading for Russian speakers, writing for verified Russian speakers.
	private static List<Optional<List<Set<Long>>>> russianThenVerified() {
		return List.of(Optional.of(List.of(Set.of(RUSSIAN))), Optional.of(List.of(Set.of(RUSSIAN), Set.of(VERIFIED))));
	}

	// What Discord lets a member holding the roles do in the channel, by the roles' overwrites alone, with @everyone kept
	// out: every role's allow, and nothing without seeing the channel.
	private static Set<Permission> seen(RoleEntries entries, Set<Long> held) {
		EnumSet<Permission> allowed = EnumSet.noneOf(Permission.class);
		held.stream().map(entries.getOverwrites()::get).filter(Objects::nonNull).forEach(overwrite -> allowed.addAll(overwrite.getAllow()));

		return allowed.contains(Permission.VIEW_CHANNEL) ? allowed : Set.of();
	}

	// An entry with requires, which roles may stand for.
	private static AccessEntry gated(@Nullable AccessLevel level, @Nullable Permission deny) {
		Node line = Node.Mapping.of("language", new Node.Scalar("ru"));

		return new AccessEntry(level, Requirements.of(new Node.Sequence(List.of(line))), null, deny == null ? null : List.of(deny));
	}
}
