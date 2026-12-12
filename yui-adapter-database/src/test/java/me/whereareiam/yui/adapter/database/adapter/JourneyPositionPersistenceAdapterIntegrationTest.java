package me.whereareiam.yui.adapter.database.adapter;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import me.whereareiam.yui.adapter.database.TestDatabaseConfiguration;
import me.whereareiam.yui.adapter.database.TestDatabases;
import me.whereareiam.yui.api.model.journey.session.JourneyPosition;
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
 * Tests {@link JourneyPositionPersistenceAdapter}  on a real database, once on each database Yui supports: H2 in memory, and
 * PostgreSQL and MariaDB in Docker, which are skipped without it.
 */
@Tag("integration")
class JourneyPositionPersistenceAdapterIntegrationTest {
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
		private JourneyPositionPersistenceAdapter adapter;

		@Test
		void save_APositionOfTheSameJourneyAndMember_ReplacesTheOneKept() {
			adapter.save(new JourneyPosition("onboarding", 7L, "welcome", NOON, NOON));
			adapter.save(new JourneyPosition("onboarding", 7L, "languages", NOON, NOON.plusSeconds(60)));
			adapter.save(new JourneyPosition("onboarding", 8L, "welcome", NOON, NOON));
			reread();

			assertEquals(Set.of(
					new JourneyPosition("onboarding", 7L, "languages", NOON, NOON.plusSeconds(60)),
					new JourneyPosition("onboarding", 8L, "welcome", NOON, NOON)
			), Set.copyOf(adapter.all()));
		}

		@Test
		void remove_TakesOnlyThatMembersPosition() {
			adapter.save(new JourneyPosition("onboarding", 7L, "welcome", NOON, NOON));
			adapter.save(new JourneyPosition("topics", 7L, "pick", NOON, NOON));
			reread();

			adapter.remove("onboarding", 7L);
			reread();

			assertEquals(List.of(new JourneyPosition("topics", 7L, "pick", NOON, NOON)), adapter.all());
		}

		// Writes what is pending and forgets loaded entities, so the next search reads the table.
		private void reread() {
			entityManager.flush();
			entityManager.clear();
		}
	}
}
