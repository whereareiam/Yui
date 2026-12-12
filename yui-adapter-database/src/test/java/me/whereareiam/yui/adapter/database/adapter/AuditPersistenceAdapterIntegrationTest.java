package me.whereareiam.yui.adapter.database.adapter;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import me.whereareiam.yui.adapter.database.TestDatabaseConfiguration;
import me.whereareiam.yui.api.persistence.core.AuditPersistence.Record;
import me.whereareiam.yui.api.type.AuditCategory;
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

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests {@link AuditPersistenceAdapter} on a real database, once on each database Yui supports: H2 in memory, and
 * PostgreSQL and MariaDB in Docker, which are skipped without it.
 */
@Tag("integration")
class AuditPersistenceAdapterIntegrationTest {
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
