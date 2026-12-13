package me.whereareiam.yui.rooms.persistence;

import me.whereareiam.yui.rooms.RoomsTestbed;
import me.whereareiam.yui.rooms.model.KeptRoom;
import me.whereareiam.yui.rooms.model.Setup;
import me.whereareiam.yui.rooms.type.Admission;
import me.whereareiam.yui.rooms.type.Departure;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What Rooms keeps of open rooms through a restart.
 */
class RoomStoreTest {
	private final RoomStore rooms = RoomsTestbed.store();

	@Test
	void aRoom_IsReadBackAsItWasKept() {
		Setup setup = Setup.first(Departure.ASK, 4).toBuilder()
				.name("Ranked")
				.admission(Admission.LANGUAGES)
				.languages(Set.of(DiscordLocale.GERMAN, DiscordLocale.ENGLISH_US))
				.visible(false)
				.build();
		KeptRoom room = KeptRoom.builder().channel(50).setup(setup).barred(12L).locked(true).build();

		rooms.save(room);

		assertEquals(room, rooms.all().getFirst());
	}

	@Test
	void savingAgain_ReplacesWhoIsBarred() {
		KeptRoom room = KeptRoom.builder().channel(50).setup(Setup.first(Departure.PASS_ON, 0)).barred(11L).build();
		rooms.save(room);
		rooms.save(room.toBuilder().clearBarred().barred(12L).build());

		assertEquals(Set.of(12L), rooms.all().getFirst().getBarred());
	}

	@Test
	void aRemovedRoom_IsGone() {
		rooms.save(KeptRoom.builder().channel(50).setup(Setup.first(Departure.PASS_ON, 0)).barred(11L).build());
		rooms.remove(50);

		assertTrue(rooms.all().isEmpty());
	}
}
