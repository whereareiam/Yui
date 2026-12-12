package me.whereareiam.yui.adapter.database.adapter;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import me.whereareiam.yui.adapter.database.TestDatabaseConfiguration;
import me.whereareiam.yui.adapter.database.TestDatabases;
import me.whereareiam.yui.api.persistence.core.AuditPersistence.Record;
import me.whereareiam.yui.api.type.AuditCategory;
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

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests {@link AuditPersistenceAdapter} on a real database, once on each database Yui supports: H2 in memory, and
 * PostgreSQL and MariaDB in Docker, which are skipped without it.
 */
@Tag("integration")
class AuditPersistenceAdapterIntegrationTest {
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
		private static final Instant NOON = Instant.parse("2026-11-13T12:00:00Z");

		@PersistenceContext
		private EntityManager entityManager;

		@Autowired
		private AuditPersistenceAdapter adapter;

		@Test
		void search_ReturnsTheNewestFirst() {
			adapter.save(new Record(AuditCategory.MODERATION, "member.kick", NOON, "First"));
			adapter.save(new Record(AuditCategory.MODERATION, "member.ban", NOON.plusSeconds(60), "Second"));
			reread();

			List<Record> found = adapter.search(null, null, 10);

			assertEquals(List.of("Second", "First"), found.stream().map(Record::getContent).toList());
		}

		@Test
		void search_ByCategoryAndPartOfTheEntry_KeepsOnlyThoseThatMatch() {
			adapter.save(new Record(AuditCategory.MODERATION, "member.kick", NOON, "Kicked"));
			adapter.save(new Record(AuditCategory.MEMBERS, "member.join", NOON, "Joined"));
			adapter.save(new Record(AuditCategory.MODERATION, "message.delete", NOON, "Deleted"));
			reread();

			List<Record> found = adapter.search(AuditCategory.MODERATION, "member", 10);

			assertEquals(List.of(new Record(AuditCategory.MODERATION, "member.kick", NOON, "Kicked")), found);
		}

		@Test
		void search_ReturnsNoMoreThanTheLimit() {
			for (int index = 0; index < 5; index++)
				adapter.save(new Record(AuditCategory.MEMBERS, "member.join", NOON.plusSeconds(index), "Joined " + index));
			reread();

			assertEquals(2, adapter.search(null, null, 2).size());
		}

		@Test
		void save_ALongText_IsCutToTheColumn() {
			adapter.save(new Record(AuditCategory.MEMBERS, "member.join", NOON, "x".repeat(5000)));
			reread();

			assertEquals(4000, adapter.search(null, null, 1).getFirst().getContent().length());
		}

		@Test
		void removeBefore_RemovesOnlyOlderEntries() {
			adapter.save(new Record(AuditCategory.MEMBERS, "member.join", NOON.minusSeconds(3600), "Old"));
			adapter.save(new Record(AuditCategory.MEMBERS, "member.join", NOON, "New"));
			reread();

			assertEquals(1, adapter.removeBefore(NOON));
			reread();

			assertEquals(List.of("New"), adapter.search(null, null, 10).stream().map(Record::getContent).toList());
		}

		// Writes what is pending and forgets loaded entities, so the next search reads the table.
		private void reread() {
			entityManager.flush();
			entityManager.clear();
		}
	}
}
