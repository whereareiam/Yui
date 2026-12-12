package me.whereareiam.yui.adapter.database.adapter;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import me.whereareiam.yui.adapter.database.TestDatabaseConfiguration;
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

import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests {@link AuthorityPersistenceAdapter} on a real database, once on each database Yui supports: H2 in memory, and
 * PostgreSQL and MariaDB in Docker, which are skipped without it.
 */
@Tag("integration")
class AuthorityPersistenceAdapterIntegrationTest {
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
		@PersistenceContext
		private EntityManager entityManager;

		@Autowired
		private AuthorityPersistenceAdapter adapter;

		@Test
		void madeChannel_KeepsTheLatestIdOfAKey() {
			adapter.madeChannel("category/socialismus", 1L);
			adapter.madeChannel("channel/s-help-ru", 2L);
			adapter.madeChannel("channel/s-help-ru", 3L);
			reread();

			assertEquals(Map.of("category/socialismus", 1L, "channel/s-help-ru", 3L), adapter.madeChannels());

			adapter.forgetChannel("category/socialismus");
			reread();

			assertEquals(Map.of("channel/s-help-ru", 3L), adapter.madeChannels());
		}

		@Test
		void overwrites_AreKeptPerChannel() {
			adapter.wroteOverwrites(10L, Set.of(7L, 8L, 9L));
			adapter.wroteOverwrites(11L, Set.of(7L));
			reread();

			adapter.forgetOverwrites(10L, Set.of(8L));
			reread();

			assertEquals(Set.of(7L, 9L), adapter.overwrites(10L));
			assertEquals(Set.of(7L), adapter.overwrites(11L));
		}

		@Test
		void forgetChannelOverwrites_LeavesOtherChannels() {
			adapter.wroteOverwrites(10L, Set.of(7L, 8L));
			adapter.wroteOverwrites(11L, Set.of(7L));
			reread();

			adapter.forgetChannelOverwrites(10L);
			reread();

			assertEquals(Set.of(), adapter.overwrites(10L));
			assertEquals(Set.of(7L), adapter.overwrites(11L));
		}

		@Test
		void forgetMember_SaysWhichChannelsTheyHadOverwritesOn() {
			adapter.wroteOverwrites(10L, Set.of(7L, 8L));
			adapter.wroteOverwrites(11L, Set.of(7L));
			reread();

			assertEquals(Set.of(10L, 11L), adapter.forgetMember(7L));
			reread();

			assertEquals(Set.of(8L), adapter.overwrites(10L));
			assertEquals(Set.of(), adapter.overwrites(11L));
		}

		// Writes what is pending and forgets loaded entities, so the next search reads the table.
		private void reread() {
			entityManager.flush();
			entityManager.clear();
		}
	}
}
