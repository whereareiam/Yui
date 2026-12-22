package me.whereareiam.yui.adapter.database.server;

import me.whereareiam.yui.adapter.database.Migrations;
import me.whereareiam.yui.adapter.database.TestDatabases;
import me.whereareiam.yui.api.limit.Subject;
import me.whereareiam.yui.api.persistence.core.LimitPersistence;
import me.whereareiam.yui.api.persistence.core.LimitPersistence.Window;
import me.whereareiam.yui.api.type.DatabaseType;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.configuration.FluentConfiguration;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import javax.sql.DataSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests that Yui's migrations, as {@link PersistenceConfiguration} runs them, carry the data stored before them, once
 * on each database Yui supports: H2 in memory, and PostgreSQL and MariaDB in Docker, which are skipped without it.
 */
@Tag("integration")
class PersistenceConfigurationIntegrationTest {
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
	@SpringBootTest(classes = TestServer.class)
	abstract static class Checks {
		private static final Instant NOON = Instant.parse("2026-12-12T12:00:00Z");

		@Autowired
		private DataSource dataSource;

		@Autowired
		private DatabaseType databaseType;

		@Autowired
		private LimitPersistence limits;

		@Test
		void limitSubjects_KeepAWindowStoredBeforeAsAMembers() throws SQLException {
			Flyway before = yuis().cleanDisabled(false).target("7").load();
			before.clean();
			before.migrate();
			keepBefore("conversation:onboarding", 123456789012345678L, 3);
			Timestamp endsAt = endsAt();

			yuis().load().migrate();

			Window window = limits.find("conversation:onboarding", Subject.member(123456789012345678L)).orElseThrow();
			assertEquals(3, window.getTaken());
			assertEquals(endsAt, endsAt());
		}

		// Flyway over Yui's migrations, as Yui runs them.
		private FluentConfiguration yuis() {
			return Migrations.flyway(getClass().getClassLoader(), dataSource, databaseType, "db/migration/yui/")
					.table("yui_schema_history");
		}

		// Writes a window as the table kept it before the migration: by a member's id, with its uses.
		private void keepBefore(String bucket, long member, int uses) throws SQLException {
			String insert = "INSERT INTO yui_limits (bucket, subject_id, ends_at, uses) VALUES (?, ?, ?, ?)";
			try (Connection connection = dataSource.getConnection();
			     PreparedStatement statement = connection.prepareStatement(insert)) {
				statement.setString(1, bucket);
				statement.setLong(2, member);
				statement.setTimestamp(3, Timestamp.from(NOON));
				statement.setInt(4, uses);
				statement.executeUpdate();
			}
		}

		// When the one window of the table ends, as the database gives it, so the migration is seen to keep it as it was.
		private Timestamp endsAt() throws SQLException {
			try (Connection connection = dataSource.getConnection();
			     Statement statement = connection.createStatement();
			     ResultSet rows = statement.executeQuery("SELECT ends_at FROM yui_limits")) {
				rows.next();

				return rows.getTimestamp(1);
			}
		}
	}
}
