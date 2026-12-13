package me.whereareiam.yui.feeds.source.rss;

import me.whereareiam.yui.api.persistence.MigrationLayout;
import org.junit.jupiter.api.Test;

import java.util.Set;

/**
 * The news feeds' migrations are each written once, for every database.
 */
class RssFeedTest {
	@Test
	void migrations_AreWrittenOnce() {
		MigrationLayout.check("db/migration/feeds-rss/", Set.of());
	}
}
