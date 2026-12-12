package me.whereareiam.yui.adapter.database.adapter;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import me.whereareiam.yui.adapter.database.TestDatabaseConfiguration;
import me.whereareiam.yui.adapter.database.TestDatabases;
import me.whereareiam.yui.api.model.PanelMessage;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests {@link PanelPersistenceAdapter} on a real database, once on each database Yui supports: H2 in memory, and
 * PostgreSQL and MariaDB in Docker, which are skipped without it.
 */
@Tag("integration")
class PanelPersistenceAdapterIntegrationTest {
	@Nested
	class OnH2 extends Checks {
		@DynamicPropertySource
		static void database(DynamicPropertyRegistry registry) {
			TestDatabases.h2(registry);
		}
	}

	@Nested
	@Testcontainers(disabledWithoutDocker = true)
	class OnPostgresql extends Checks {
		@DynamicPropertySource
		static void database(DynamicPropertyRegistry registry) {
			TestDatabases.postgresql(registry);
		}
	}

	@Nested
	@Testcontainers(disabledWithoutDocker = true)
	class OnMariadb extends Checks {
		@DynamicPropertySource
		static void database(DynamicPropertyRegistry registry) {
			TestDatabases.mariadb(registry);
		}
	}

	/**
	 * The tests themselves, which each database above runs.
	 */
	@Transactional
	@SpringBootTest(classes = TestDatabaseConfiguration.class)
	abstract static class Checks {
		@PersistenceContext
		private EntityManager entityManager;

		@Autowired
		private PanelPersistenceAdapter adapter;

		@Test
		void save_KeepsTheLatestMessageOfAPanel() {
			adapter.save(new PanelMessage("rules", 1L, 10L, "a"));
			adapter.save(new PanelMessage("rules", 2L, 11L, "b"));
			reread();

			assertEquals(Optional.of(new PanelMessage("rules", 2L, 11L, "b")), adapter.message("rules"));
		}

		@Test
		void byMessage_FindsThePanelOfAMessage() {
			adapter.save(new PanelMessage("rules", 1L, 10L, null));
			adapter.save(new PanelMessage("tickets:ticket-7", 2L, 20L, "d"));
			reread();

			assertEquals(Optional.of("tickets:ticket-7"), adapter.byMessage(20L).map(PanelMessage::getPanel));
			assertEquals(Optional.empty(), adapter.byMessage(30L));
		}

		@Test
		void forget_LeavesOtherPanels() {
			adapter.save(new PanelMessage("rules", 1L, 10L, null));
			adapter.save(new PanelMessage("guide", 1L, 11L, null));
			reread();

			adapter.forget("rules");
			reread();

			assertEquals(List.of("guide"), adapter.all().stream().map(PanelMessage::getPanel).toList());
		}

		// Writes what is pending and forgets loaded entities, so the next search reads the table.
		private void reread() {
			entityManager.flush();
			entityManager.clear();
		}
	}
}
