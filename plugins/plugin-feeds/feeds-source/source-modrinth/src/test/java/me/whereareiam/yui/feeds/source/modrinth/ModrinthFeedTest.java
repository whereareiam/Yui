package me.whereareiam.yui.feeds.source.modrinth;

import me.whereareiam.yui.api.persistence.MigrationLayout;
import org.junit.jupiter.api.Test;

import java.util.Set;

/**
 * Modrinth's migrations are each written once, for every database.
 */
class ModrinthFeedTest {
	@Test
	void migrations_AreWrittenOnce() {
		MigrationLayout.check("db/migration/feeds-modrinth/", Set.of());
	}
}
