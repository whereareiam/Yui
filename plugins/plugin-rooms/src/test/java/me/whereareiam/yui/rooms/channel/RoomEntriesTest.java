package me.whereareiam.yui.rooms.channel;

import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.authority.AccessEntry;
import me.whereareiam.yui.api.authority.type.AccessLevel;
import me.whereareiam.yui.api.type.ConfigurationType;
import me.whereareiam.yui.common.configuration.ConfiguraConfiguration;
import me.whereareiam.yui.common.configuration.ConfiguraReader;
import me.whereareiam.yui.rooms.model.KeptRoom;
import me.whereareiam.yui.rooms.model.Setup;
import me.whereareiam.yui.rooms.type.Admission;
import me.whereareiam.yui.rooms.type.Departure;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Whom a room lets in besides its owner and invited members, as the access entries of its conversation.
 */
class RoomEntriesTest {
	private static final long STRANGER = 12;
	private static final AccessEntry EVERYONE_JOINS = new AccessEntry(AccessLevel.VOICE, Requirements.none(), null, null);
	private static final AccessEntry EVERYONE_SEES = new AccessEntry(AccessLevel.READ, Requirements.none(), null, null);

	private final ConfiguraReader reader = new ConfiguraReader(ConfiguraConfiguration.build(ConfigurationType.YAML, MappedAtlas::empty));
	private final RoomEntries entries = new RoomEntries(reader);

	@Test
	void aRoomForEveryone_LetsEveryoneJoin() {
		assertEquals(List.of(EVERYONE_JOINS), entries.of(room(setup(Admission.EVERYONE).build())));
	}

	@Test
	void aRoomForRoles_IsSeenByEveryone_AndJoinedByHoldersOfAnyOfItsRoles() {
		List<AccessEntry> kept = entries.of(room(setup(Admission.ROLES).roles(Set.of(100L, 101L)).build()));

		assertEquals(EVERYONE_SEES, kept.getFirst());
		assertTrue(kept.contains(voice("role", 100L)));
		assertTrue(kept.contains(voice("role", 101L)));
	}

	@Test
	void aHiddenRoomForLanguages_HasNoEntryForEveryone_AndOneForItsLanguages() {
		Setup setup = setup(Admission.LANGUAGES).languages(Set.of(DiscordLocale.GERMAN)).visible(false).build();

		assertEquals(List.of(voice("language", "de")), entries.of(room(setup)));
	}

	@Test
	void aLockedRoom_DropsItsRule_SoOnlyItsPeopleJoin() {
		KeptRoom room = room(setup(Admission.ROLES).roles(Set.of(100L)).build()).toBuilder().locked(true).build();

		assertEquals(List.of(EVERYONE_SEES), entries.of(room));
	}

	@Test
	void kickedMembers_AreDeniedJoining_AndSeeingAHiddenRoom() {
		KeptRoom seen = room(setup(Admission.EVERYONE).build()).toBuilder().barred(STRANGER).build();
		KeptRoom hidden = room(setup(Admission.INVITED).visible(false).build()).toBuilder().barred(STRANGER).build();

		assertEquals(Set.of(Permission.VOICE_CONNECT), entries.of(seen).getLast().getDeny());
		assertEquals(Set.of(Permission.VOICE_CONNECT, Permission.VIEW_CHANNEL), entries.of(hidden).getLast().getDeny());
	}

	private AccessEntry voice(String condition, Object value) {
		Requirements requires = reader.parse("- " + condition + ": [\"" + value + "\"]", Requirements.class);

		return new AccessEntry(AccessLevel.VOICE, requires, null, null);
	}

	private static Setup.SetupBuilder setup(Admission admission) {
		return Setup.first(Departure.PASS_ON, 0).toBuilder().admission(admission);
	}

	private static KeptRoom room(Setup setup) {
		return KeptRoom.builder().channel(50).setup(setup).build();
	}
}
