package me.whereareiam.yui.rooms.channel;

import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.yui.api.authority.AccessEntry;
import me.whereareiam.yui.api.authority.AccessRequirements;
import me.whereareiam.yui.api.authority.type.AccessLevel;
import me.whereareiam.yui.rooms.RoomsTestbed;
import me.whereareiam.yui.rooms.model.KeptRoom;
import me.whereareiam.yui.rooms.model.Setup;
import me.whereareiam.yui.rooms.type.Admission;
import me.whereareiam.yui.rooms.type.Departure;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Whom a room lets in besides its owner and invited members, as the access entries of its conversation: never anyone
 * its category keeps out.
 */
class RoomEntriesTest {
	private static final long STRANGER = 12;
	private static final Requirements VERIFIED = AccessRequirements.of("role", List.of("verified"));
	private static final AccessEntry MODERATORS =
			new AccessEntry(AccessLevel.MODERATE, AccessRequirements.of("role", List.of("moderator")), null, null);

	private final RoomsTestbed testbed = new RoomsTestbed();
	private final RoomEntries entries = testbed.getEntries();

	@Test
	void aRoomForEveryone_LetsEveryoneJoin_WhereEveryoneSeesTheCategory() {
		assertEquals(List.of(entry(AccessLevel.VOICE, Requirements.none())), entries.of(room(setup(Admission.EVERYONE).build())));
	}

	@Test
	void aRoomForEveryone_LetsInOnlyThoseWhoSeeTheCategory() {
		testbed.category(entry(AccessLevel.READ, VERIFIED));

		assertEquals(List.of(entry(AccessLevel.VOICE, VERIFIED)), entries.of(room(setup(Admission.EVERYONE).build())));
	}

	@Test
	void aRoomForRoles_IsSeenByTheCategorysMembers_AndItsRolesAloneShowItToNobody() {
		testbed.category(entry(AccessLevel.READ, VERIFIED));

		List<AccessEntry> kept = entries.of(room(setup(Admission.ROLES).roles(Set.of(100L, 101L)).build()));

		assertEquals(entry(AccessLevel.READ, VERIFIED), kept.getFirst());
		assertEquals(Set.of(role(100L), role(101L)),
				kept.stream().skip(1).map(AccessEntry::getRequires).collect(Collectors.toSet()));
		kept.stream().skip(1).forEach(rule -> {
			assertTrue(rule.allowed().contains(Permission.VOICE_CONNECT));
			assertFalse(rule.allowed().contains(Permission.VIEW_CHANNEL));
		});
	}

	@Test
	void aHiddenRoomForLanguages_IsSeenOnlyByThoseWhoSpeakThem_AndSeeTheCategory() {
		testbed.category(entry(AccessLevel.READ, VERIFIED));
		Setup setup = setup(Admission.LANGUAGES).languages(Set.of(DiscordLocale.GERMAN)).visible(false).build();

		Requirements german = AccessRequirements.of("language", List.of("de"));
		assertEquals(List.of(entry(AccessLevel.VOICE, AccessRequirements.both(VERIFIED, german))), entries.of(room(setup)));
	}

	@Test
	void aLockedRoom_DropsItsRule_SoOnlyItsPeopleJoin() {
		KeptRoom room = room(setup(Admission.ROLES).roles(Set.of(100L)).build()).toBuilder().locked(true).build();

		assertEquals(List.of(entry(AccessLevel.READ, Requirements.none())), entries.of(room));
	}

	@Test
	void theCategorysModerators_ModerateEvenAHiddenRoom() {
		testbed.category(entry(AccessLevel.READ, VERIFIED), MODERATORS);

		assertEquals(List.of(MODERATORS), entries.of(room(setup(Admission.INVITED).visible(false).build())));
	}

	@Test
	void whomTheCategoryKeepsOut_TheRoomKeepsOut() {
		AccessEntry keepsOut = new AccessEntry(null, role(100L), null, Set.of(Permission.VIEW_CHANNEL));
		testbed.category(entry(AccessLevel.READ, Requirements.none()), keepsOut);

		AccessEntry last = entries.of(room(setup(Admission.EVERYONE).build())).getLast();

		assertEquals(keepsOut, last);
	}

	@Test
	void aRoomNotMadeYet_LetsInNobodyElse() {
		assertEquals(List.of(), entries.of(KeptRoom.builder().setup(setup(Admission.EVERYONE).build()).build()));
	}

	@Test
	void kickedMembers_AreDeniedJoining_AndSeeingAHiddenRoom() {
		KeptRoom seen = room(setup(Admission.EVERYONE).build()).toBuilder().barred(STRANGER).build();
		KeptRoom hidden = room(setup(Admission.INVITED).visible(false).build()).toBuilder().barred(STRANGER).build();

		assertEquals(Set.of(Permission.VOICE_CONNECT), entries.of(seen).getLast().getDeny());
		assertEquals(Set.of(Permission.VOICE_CONNECT, Permission.VIEW_CHANNEL), entries.of(hidden).getLast().getDeny());
	}

	private static AccessEntry entry(AccessLevel level, Requirements requires) {
		return new AccessEntry(level, requires, null, null);
	}

	private static Requirements role(long id) {
		return AccessRequirements.of("role", List.of(id));
	}

	private static Setup.SetupBuilder setup(Admission admission) {
		return Setup.first(Departure.PASS_ON, 0).toBuilder().admission(admission);
	}

	private static KeptRoom room(Setup setup) {
		return KeptRoom.builder().channel(RoomsTestbed.ROOM).setup(setup).build();
	}
}
