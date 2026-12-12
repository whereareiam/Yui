package me.whereareiam.yui.assistant;

import me.whereareiam.yui.api.persistence.MigrationLayout;
import org.junit.jupiter.api.Test;

import java.util.Set;

class AssistantTest {
	@Test
	void migrations_AreWrittenOnce() {
		MigrationLayout.check("db/migration/" + Assistant.ID + "/", Set.of());
	}
}
