package me.whereareiam.yui.adapter.database.adapter.fluctlight;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import me.whereareiam.yui.adapter.database.TestDatabaseConfiguration;
import me.whereareiam.yui.adapter.database.entity.fluctlight.LanguageEntity;
import me.whereareiam.yui.api.persistence.core.fluctlight.FluctlightPersistence.Facts;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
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

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests {@link FluctlightPersistenceAdapter} on a real database, with the tables Yui's migrations create, once on each
 * database Yui supports: H2 in memory, and PostgreSQL and MariaDB in Docker, which are skipped without it.
 */
@Tag("integration")
class FluctlightPersistenceAdapterIntegrationTest {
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
		private static final long USER = 123L;

		@PersistenceContext
		private EntityManager entityManager;

		@Autowired
		private FluctlightPersistenceAdapter adapter;

		@Autowired
		private Flyway flyway;

		@BeforeEach
		void setUp() {
			for (DiscordLocale locale : Set.of(DiscordLocale.ENGLISH_US, DiscordLocale.GERMAN, DiscordLocale.FRENCH))
				entityManager.persist(new LanguageEntity(locale));

			entityManager.flush();
		}

		@Test
		void migrations_AreAppliedAndRecordedInYuisHistoryTable() {
			assertEquals("yui_schema_history", flyway.getConfiguration().getTable());
			assertTrue(flyway.info().applied().length >= 1);
			assertEquals(0, flyway.info().pending().length);
		}

		@Test
		void load_WhenNothingIsStored_ReturnsEmpty() {
			assertTrue(adapter.load(USER).isEmpty());
		}

		@Test
		void save_ThenLoad_ReturnsTheFacts() {
			Facts facts = new Facts(DiscordLocale.ENGLISH_US, Set.of(DiscordLocale.GERMAN, DiscordLocale.FRENCH));

			adapter.save(USER, facts);
			reread();

			assertEquals(facts, adapter.load(USER).orElseThrow());
		}

		@Test
		void save_ReplacesEarlierFacts() {
			adapter.save(USER, new Facts(DiscordLocale.ENGLISH_US, Set.of(DiscordLocale.GERMAN)));
			reread();

			Facts replaced = new Facts(DiscordLocale.FRENCH, Set.of());
			adapter.save(USER, replaced);
			reread();

			assertEquals(replaced, adapter.load(USER).orElseThrow());
		}

		@Test
		void save_WithoutPrimaryLanguage_StoresNone() {
			adapter.save(USER, new Facts(null, Set.of()));
			reread();

			assertEquals(new Facts(null, Set.of()), adapter.load(USER).orElseThrow());
		}

		@Test
		void save_WithALanguageYuiDoesNotOffer_Fails() {
			Facts facts = new Facts(DiscordLocale.JAPANESE, Set.of());

			assertThrows(IllegalArgumentException.class, () -> adapter.save(USER, facts));
		}

		// Writes what is pending and forgets loaded entities, so the next load reads the tables.
		private void reread() {
			entityManager.flush();
			entityManager.clear();
		}
	}
}
