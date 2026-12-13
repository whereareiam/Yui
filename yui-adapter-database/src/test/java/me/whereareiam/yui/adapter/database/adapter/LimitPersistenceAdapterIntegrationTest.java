package me.whereareiam.yui.adapter.database.adapter;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import me.whereareiam.yui.adapter.database.TestDatabaseConfiguration;
import me.whereareiam.yui.adapter.database.TestDatabases;
import me.whereareiam.yui.api.limit.Subject;
import me.whereareiam.yui.api.persistence.core.LimitPersistence.Window;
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
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests {@link LimitPersistenceAdapter} on a real database, once on each database Yui supports: H2 in memory, and
 * PostgreSQL and MariaDB in Docker, which are skipped without it.
 */
@Tag("integration")
class LimitPersistenceAdapterIntegrationTest {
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
		private static final Subject SEVEN = Subject.member(7L);
		private static final Subject EIGHT = Subject.member(8L);
		private static final Subject NINE = Subject.member(9L);

		@PersistenceContext
		private EntityManager entityManager;

		@Autowired
		private LimitPersistenceAdapter adapter;

		@Test
		void save_KeepsTheLatestWindowOfABucketAndSubject() {
			adapter.save("command:clear", SEVEN, new Window(NOON, 1));
			adapter.save("command:clear", SEVEN, new Window(NOON, 2));
			adapter.save("command:clear", EIGHT, new Window(NOON.plusSeconds(60), 1));
			reread();

			assertEquals(Optional.of(new Window(NOON, 2)), adapter.find("command:clear", SEVEN));
			assertEquals(Optional.of(new Window(NOON.plusSeconds(60), 1)), adapter.find("command:clear", EIGHT));
			assertEquals(Optional.empty(), adapter.find("conversation:onboarding", SEVEN));
		}

		@Test
		void save_KeepsASharedSubjectApartFromAMember() {
			adapter.save("assistant:tokens", Subject.shared("7"), new Window(NOON, 31_000_000_000L));
			adapter.save("assistant:tokens", SEVEN, new Window(NOON, 600));
			reread();

			assertEquals(Optional.of(new Window(NOON, 31_000_000_000L)), adapter.find("assistant:tokens", Subject.shared("7")));
			assertEquals(Optional.of(new Window(NOON, 600)), adapter.find("assistant:tokens", SEVEN));
		}

		@Test
		void prune_ForgetsTheWindowsThatEnded() {
			adapter.save("conversation:onboarding", SEVEN, new Window(NOON.minusSeconds(1), 1));
			adapter.save("conversation:onboarding", EIGHT, new Window(NOON, 1));
			adapter.save("conversation:onboarding", NINE, new Window(NOON.plusSeconds(1), 1));
			reread();

			assertEquals(2, adapter.prune(NOON));
			reread();

			assertEquals(Optional.empty(), adapter.find("conversation:onboarding", SEVEN));
			assertEquals(Optional.of(new Window(NOON.plusSeconds(1), 1)), adapter.find("conversation:onboarding", NINE));
		}

		// Writes what is pending and forgets loaded entities, so the next search reads the table.
		private void reread() {
			entityManager.flush();
			entityManager.clear();
		}
	}
}
