package me.whereareiam.yui.rooms;

import me.whereareiam.yui.api.persistence.MigrationLayout;
import org.junit.jupiter.api.Test;

import java.util.Set;

/**
 * Rooms' migrations are written once, for every database.
 */
class RoomsTest {
	@Test
	void migrations_AreWrittenOnce() {
		MigrationLayout.check("db/migration/" + Rooms.ID + "/", Set.of());
	}
}
