package me.whereareiam.yui.adapter.database;

import me.whereareiam.yui.api.type.DatabaseType;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;
import javax.sql.DataSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests on each database Yui supports that servers keep apart what they store, over one pool of connections.
 */
@Tag("integration")
class SchemaDataSourceIntegrationTest {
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
	@SpringBootTest(classes = TestDatabaseConfiguration.class)
	abstract static class Checks {
		@Autowired
		private SchemaDataSource own;

		@Autowired
		@Qualifier("connectionPool")
		private DataSource pool;

		@Autowired
		private DatabaseType databaseType;

		@Test
		void aTableOfOneName_IsEachSchemasOwn() {
			List<JdbcTemplate> schemas = List.of(
					new JdbcTemplate(own),
					new JdbcTemplate(own.sibling("server_1")),
					new JdbcTemplate(own.sibling("server_2"))
			);
			for (int index = 0; index < schemas.size(); index++) {
				schemas.get(index).execute("CREATE TABLE words (word INT)");
				schemas.get(index).update("INSERT INTO words VALUES (?)", index);
			}

			for (int index = 0; index < schemas.size(); index++)
				assertEquals(List.of(index), schemas.get(index).queryForList("SELECT word FROM words", Integer.class));
		}

		@Test
		void aSchemaThatIsThere_IsTakenAsItIs() {
			new JdbcTemplate(own.sibling("server_3")).execute("CREATE TABLE kept (word INT)");

			assertEquals(0, new JdbcTemplate(own.sibling("server_3")).queryForObject("SELECT COUNT(*) FROM kept", Integer.class));
		}

		@Test
		void theDatabasesOwnSchema_IsTheOneItsUserStartsIn() {
			new JdbcTemplate(pool).execute("CREATE TABLE before_servers (word INT)");

			assertEquals(0, new JdbcTemplate(SchemaDataSource.own(pool, databaseType))
					.queryForObject("SELECT COUNT(*) FROM before_servers", Integer.class));
		}
	}
}
