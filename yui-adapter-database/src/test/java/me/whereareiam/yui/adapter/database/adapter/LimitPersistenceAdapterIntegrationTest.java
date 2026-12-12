package me.whereareiam.yui.adapter.database.adapter;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import me.whereareiam.yui.adapter.database.TestDatabaseConfiguration;
import me.whereareiam.yui.api.persistence.core.LimitPersistence.Window;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mariadb.MariaDBContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests {@link LimitPersistenceAdapter} on a real database, once on each database Yui supports: H2 in memory, and
 * PostgreSQL and MariaDB in Docker, which are skipped without it.
 */
@Tag("integration")
class LimitPersistenceAdapterIntegrationTest {
	@Nested
	@TestPropertySource(properties = {
			"test.database.type=H2",
			"test.database.url=jdbc:h2:mem:yui;DB_CLOSE_DELAY=-1",
			"test.database.username=sa",
			"test.database.password="
	})
	class OnH2 extends Checks {
	}

	@Nested
	@Testcontainers(disabledWithoutDocker = true)
	class OnPostgresql extends Checks {
		@Container
		static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:18.1");

		@DynamicPropertySource
		static void database(DynamicPropertyRegistry registry) {
			registry.add("test.database.type", () -> "POSTGRESQL");
			registry.add("test.database.url", postgres::getJdbcUrl);
			registry.add("test.database.username", postgres::getUsername);
			registry.add("test.database.password", postgres::getPassword);
		}
	}

	@Nested
	@Testcontainers(disabledWithoutDocker = true)
	class OnMariadb extends Checks {
		@Container
		static MariaDBContainer mariadb = new MariaDBContainer("mariadb:11.8");

		@DynamicPropertySource
		static void database(DynamicPropertyRegistry registry) {
			registry.add("test.database.type", () -> "MARIADB");
			registry.add("test.database.url", mariadb::getJdbcUrl);
			registry.add("test.database.username", mariadb::getUsername);
			registry.add("test.database.password", mariadb::getPassword);
		}
	}

	/**
	 * The tests themselves, which each database above runs.
	 */
	@Transactional
	@SpringBootTest(classes = TestDatabaseConfiguration.class)
	abstract static class Checks {
		private static final Instant NOON = Instant.parse("2026-12-12T12:00:00Z");

		@PersistenceContext
		private EntityManager entityManager;

		@Autowired
		private LimitPersistenceAdapter adapter;

		@Test
		void save_KeepsTheLatestWindowOfABucketAndSubject() {
			adapter.save("command:clear", 7L, new Window(NOON, 1));
			adapter.save("command:clear", 7L, new Window(NOON, 2));
			adapter.save("command:clear", 8L, new Window(NOON.plusSeconds(60), 1));
			reread();

			assertEquals(Optional.of(new Window(NOON, 2)), adapter.find("command:clear", 7L));
			assertEquals(Optional.of(new Window(NOON.plusSeconds(60), 1)), adapter.find("command:clear", 8L));
			assertEquals(Optional.empty(), adapter.find("conversation:onboarding", 7L));
		}

		@Test
		void prune_ForgetsTheWindowsThatEnded() {
			adapter.save("conversation:onboarding", 7L, new Window(NOON.minusSeconds(1), 1));
			adapter.save("conversation:onboarding", 8L, new Window(NOON, 1));
			adapter.save("conversation:onboarding", 9L, new Window(NOON.plusSeconds(1), 1));
			reread();

			assertEquals(2, adapter.prune(NOON));
			reread();

			assertEquals(Optional.empty(), adapter.find("conversation:onboarding", 7L));
			assertEquals(Optional.of(new Window(NOON.plusSeconds(1), 1)), adapter.find("conversation:onboarding", 9L));
		}

		// Writes what is pending and forgets loaded entities, so the next search reads the table.
		private void reread() {
			entityManager.flush();
			entityManager.clear();
		}
	}
}
