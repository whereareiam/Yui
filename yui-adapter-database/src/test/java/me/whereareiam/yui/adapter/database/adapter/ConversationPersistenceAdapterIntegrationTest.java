package me.whereareiam.yui.adapter.database.adapter;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import me.whereareiam.yui.adapter.database.TestDatabaseConfiguration;
import me.whereareiam.yui.adapter.database.TestDatabases;
import me.whereareiam.yui.api.conversation.ConversationPart;
import me.whereareiam.yui.api.persistence.core.ConversationPersistence.Stored;
import me.whereareiam.yui.api.type.ConversationType;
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
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests {@link ConversationPersistenceAdapter}  on a real database, once on each database Yui supports: H2 in memory, and
 * PostgreSQL and MariaDB in Docker, which are skipped without it.
 */
@Tag("integration")
class ConversationPersistenceAdapterIntegrationTest {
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
		private static final ConversationPart OPENER = ConversationPart.builder("opener").counted(true).transcript(true).build();
		private static final ConversationPart HELPER = ConversationPart.builder("helper").build();

		@PersistenceContext
		private EntityManager entityManager;

		@Autowired
		private ConversationPersistenceAdapter adapter;

		@Test
		void save_KeepsTheConversationWithItsPeopleAndTheirParts() {
			Stored ticket = new Stored(100L, "tickets", ConversationType.THREAD, Map.of(7L, OPENER, 8L, HELPER), true, NOON);
			adapter.save(ticket);
			reread();

			assertEquals(List.of(ticket), adapter.all());
		}

		@Test
		void remove_TakesTheConversationAndItsPeople() {
			adapter.save(new Stored(100L, "onboarding", ConversationType.DIRECT, Map.of(7L, ConversationPart.MEMBER), false, NOON));
			adapter.save(new Stored(101L, "onboarding", ConversationType.CHANNEL, Map.of(8L, ConversationPart.MEMBER), false, NOON));
			reread();

			adapter.remove(100L);
			reread();

			assertEquals(List.of(101L), adapter.all().stream().map(Stored::getChannel).toList());
		}

		// Writes what is pending and forgets loaded entities, so the next search reads the table.
		private void reread() {
			entityManager.flush();
			entityManager.clear();
		}
	}
}
