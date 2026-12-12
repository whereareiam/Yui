package me.whereareiam.yui.tickets;

import me.whereareiam.yui.api.persistence.MigrationLayout;
import org.junit.jupiter.api.Test;

import java.util.Set;

/**
 * Tickets' migrations are each written once, for every database.
 */
class TicketsTest {
	@Test
	void migrations_AreWrittenOnce() {
		MigrationLayout.check("db/migration/tickets/", Set.of());
	}
}
