package me.whereareiam.yui.adapter.database.adapter.deadline;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import me.whereareiam.yui.adapter.database.TestDatabaseConfiguration;
import me.whereareiam.yui.adapter.database.TestDatabases;
import me.whereareiam.yui.api.deadline.Deadline;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Testcontainers;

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
		void save_ADeadlineAnAnswerSetOff_ReadsBackWhoAnsweredAndWhatTheyChose() {
			Deadline answered = new Deadline("tickets:close.3", "tickets:close", "3", NOON, 7L, "solved");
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
