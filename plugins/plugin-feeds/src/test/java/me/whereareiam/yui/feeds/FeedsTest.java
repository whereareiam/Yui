package me.whereareiam.yui.feeds;

import me.whereareiam.yui.api.persistence.MigrationLayout;
import org.junit.jupiter.api.Test;

import java.util.Set;

/**
 * Feeds' migrations are each written once, for every database.
 */
class FeedsTest {
	@Test
	void migrations_AreWrittenOnce() {
		MigrationLayout.check("db/migration/feeds/", Set.of());
	}
}
