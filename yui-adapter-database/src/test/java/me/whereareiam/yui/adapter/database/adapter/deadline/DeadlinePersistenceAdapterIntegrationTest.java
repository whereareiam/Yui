package me.whereareiam.yui.adapter.database.adapter.deadline;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import me.whereareiam.yui.adapter.database.TestDatabaseConfiguration;
import me.whereareiam.yui.api.deadline.Deadline;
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
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests {@link DeadlinePersistenceAdapter} on a real database, once on each database Yui supports: H2 in memory, and
 * PostgreSQL and MariaDB in Docker, which are skipped without it.
 */
@Tag("integration")
class DeadlinePersistenceAdapterIntegrationTest {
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
		private DeadlinePersistenceAdapter adapter;

		@Test
		void save_ADeadlineOfTheSameKey_ReplacesTheOneKept() {
			adapter.save(new Deadline("conversation.quiet:1", "conversation.quiet", "1", NOON));
			adapter.save(new Deadline("conversation.quiet:1", "conversation.quiet", "1", NOON.plusSeconds(60)));
			adapter.save(new Deadline("onboarding:follow-up.2", "onboarding:expire", "2", NOON));
			reread();

			assertEquals(Set.of(
					new Deadline("conversation.quiet:1", "conversation.quiet", "1", NOON.plusSeconds(60)),
					new Deadline("onboarding:follow-up.2", "onboarding:expire", "2", NOON)
			), Set.copyOf(adapter.all()));
		}

		@Test
		void save_ADeadlineAnAnswerSetOff_ReadsBackWhoAnswered() {
			Deadline answered = new Deadline("tickets:close.3", "tickets:close", "3", NOON, 7L);
			adapter.save(answered);
			reread();

			assertEquals(List.of(answered), adapter.all());
		}

		@Test
		void remove_TakesOnlyThatDeadline() {
			adapter.save(new Deadline("conversation.quiet:1", "conversation.quiet", "1", NOON));
			adapter.save(new Deadline("conversation.quiet:2", "conversation.quiet", "2", NOON));
			reread();

			adapter.remove("conversation.quiet:1");
			reread();

			assertEquals(List.of(new Deadline("conversation.quiet:2", "conversation.quiet", "2", NOON)), adapter.all());
		}

		// Writes what is pending and forgets loaded entities, so the next search reads the table.
		private void reread() {
			entityManager.flush();
			entityManager.clear();
		}
	}
}
