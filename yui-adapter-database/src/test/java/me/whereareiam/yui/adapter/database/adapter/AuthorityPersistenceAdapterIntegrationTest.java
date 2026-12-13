package me.whereareiam.yui.adapter.database.adapter;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import me.whereareiam.yui.adapter.database.TestDatabaseConfiguration;
import me.whereareiam.yui.adapter.database.TestDatabases;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Testcontainers;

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
		void madeRole_KeepsTheLatestIdOfAKey() {
			adapter.madeRole("anvil", 1L);
			adapter.madeRole("forgejo-theme", 2L);
			adapter.madeRole("forgejo-theme", 3L);
			reread();

			assertEquals(Map.of("anvil", 1L, "forgejo-theme", 3L), adapter.madeRoles());

			adapter.forgetRole("anvil");
			reread();

			assertEquals(Map.of("forgejo-theme", 3L), adapter.madeRoles());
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
		void roleOverwrites_AreKeptPerChannel() {
			adapter.wroteRoleOverwrites(10L, Set.of(70L, 80L));
			adapter.wroteRoleOverwrites(11L, Set.of(70L));
			reread();

			adapter.forgetRoleOverwrites(10L, Set.of(80L));
			reread();

			assertEquals(Set.of(70L), adapter.roleOverwrites(10L));
			assertEquals(Set.of(70L), adapter.roleOverwrites(11L));
		}

		@Test
		void forgetChannelOverwrites_LeavesOtherChannels() {
			adapter.wroteOverwrites(10L, Set.of(7L, 8L));
			adapter.wroteOverwrites(11L, Set.of(7L));
			adapter.wroteRoleOverwrites(10L, Set.of(70L));
			adapter.wroteRoleOverwrites(11L, Set.of(70L));
			reread();

			adapter.forgetChannelOverwrites(10L);
			reread();

			assertEquals(Set.of(), adapter.overwrites(10L));
			assertEquals(Set.of(7L), adapter.overwrites(11L));
			assertEquals(Set.of(), adapter.roleOverwrites(10L));
			assertEquals(Set.of(70L), adapter.roleOverwrites(11L));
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
