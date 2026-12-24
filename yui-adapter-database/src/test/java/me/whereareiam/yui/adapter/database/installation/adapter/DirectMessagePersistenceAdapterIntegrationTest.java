package me.whereareiam.yui.adapter.database.installation.adapter;

import me.whereareiam.yui.adapter.database.TestDatabases;
import me.whereareiam.yui.adapter.database.installation.TestInstallation;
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
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests {@link DirectMessagePersistenceAdapter} on each database Yui supports: H2 in memory, and PostgreSQL and MariaDB
 * in Docker, which are skipped without it.
 */
@Tag("integration")
class DirectMessagePersistenceAdapterIntegrationTest {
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
	@SpringBootTest(classes = TestInstallation.class)
	abstract static class Checks {
		private static final Instant NOON = Instant.parse("2026-12-12T12:00:00Z");

		@Autowired
		private DirectMessagePersistenceAdapter adapter;

		@Test
		void aDirectMessage_IsLoadedWithItsLastServer() {
			adapter.save(7, 1);
			adapter.save(7, 2);

			assertEquals(Map.of(7L, 2L), adapter.load());
		}

		@Test
		void notes_AreKept_UntilTheyAreForgotten() {
			adapter.saveNote(8, 1, NOON.minusSeconds(1));
			adapter.saveNote(9, 2, NOON);

			adapter.forgetNotes(NOON);

			assertEquals(Optional.empty(), adapter.note(8));
			assertEquals(Optional.of(2L), adapter.note(9));
		}
	}
}
