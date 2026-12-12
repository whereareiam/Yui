package me.whereareiam.yui.interests;

import me.whereareiam.yui.api.persistence.MigrationLayout;
import org.junit.jupiter.api.Test;

import java.util.Set;

class InterestsTest {
	@Test
	void migrations_AreWrittenOnce() {
		MigrationLayout.check("db/migration/" + Interests.ID + "/", Set.of());
	}
}
