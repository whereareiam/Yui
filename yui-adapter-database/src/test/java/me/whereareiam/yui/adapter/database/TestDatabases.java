package me.whereareiam.yui.adapter.database;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.yui.api.type.DatabaseType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.testcontainers.lifecycle.Startable;
import org.testcontainers.mariadb.MariaDBContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * The databases the tests run on: a fresh, empty database for each test that asks for one, on one PostgreSQL and one
 * MariaDB container shared by the whole test run, and in H2's memory. The containers start the first time a test asks
 * for their database, so a run without Docker never touches them, and stop with the test run.
 *
 * <p>Each database is reached with timeouts, so a connection that stalls, such as one through a port forward of the
 * container, fails the test within seconds instead of waiting forever.
 *
 * <p>A test calls one of these from its {@code @DynamicPropertySource} method, which Spring runs once for each context
 * it starts, so each test class gets its database of its own.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class TestDatabases {
	/**
	 * How long a test waits for a connection from its pool before it fails.
	 */
	public static final Duration CONNECTION_TIMEOUT = Duration.ofSeconds(30);

	private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);
	private static final Duration LOGIN_TIMEOUT = Duration.ofSeconds(20);
	private static final Duration SOCKET_TIMEOUT = Duration.ofSeconds(60);

	private static final AtomicInteger DATABASES = new AtomicInteger();

	/**
	 * Registers a fresh H2 database in memory as the {@code test.database.*} properties.
	 *
	 * @param registry the properties of the test's context
	 */
	public static void h2(DynamicPropertyRegistry registry) {
		register(registry, DatabaseType.H2, "jdbc:h2:mem:" + nextName() + ";DB_CLOSE_DELAY=-1", "sa", "");
	}

	/**
	 * Creates a fresh database on the shared PostgreSQL container and registers it as the {@code test.database.*}
	 * properties.
	 *
	 * @param registry the properties of the test's context
	 */
	public static void postgresql(DynamicPropertyRegistry registry) {
		PostgreSQLContainer container = Postgresql.CONTAINER;
		String name = nextName();
		execute(postgresqlUrl(container, container.getDatabaseName()), container.getUsername(), container.getPassword(),
				"CREATE DATABASE " + name);

		register(registry, DatabaseType.POSTGRESQL, postgresqlUrl(container, name), container.getUsername(), container.getPassword());
	}

	/**
	 * Creates a fresh database on the shared MariaDB container, open to its user, and registers it as the
	 * {@code test.database.*} properties.
	 *
	 * @param registry the properties of the test's context
	 */
	public static void mariadb(DynamicPropertyRegistry registry) {
		MariaDBContainer container = Mariadb.CONTAINER;
		String name = nextName();
		execute(mariadbUrl(container, container.getDatabaseName()), "root", container.getPassword(),
				"CREATE DATABASE " + name,
				"GRANT ALL PRIVILEGES ON " + name + ".* TO '" + container.getUsername() + "'@'%'",
				"GRANT ALL PRIVILEGES ON `" + name + "\\_%`.* TO '" + container.getUsername() + "'@'%'");

		register(registry, DatabaseType.MARIADB, mariadbUrl(container, name), container.getUsername(), container.getPassword());
	}

	private static String nextName() {
		return "yui_" + DATABASES.incrementAndGet();
	}

	private static String postgresqlUrl(PostgreSQLContainer container, String database) {
		return "jdbc:postgresql://" + container.getHost() + ":" + container.getFirstMappedPort()
				+ "/" + database
				+ "?connectTimeout=" + CONNECT_TIMEOUT.toSeconds()
				+ "&loginTimeout=" + LOGIN_TIMEOUT.toSeconds()
				+ "&socketTimeout=" + SOCKET_TIMEOUT.toSeconds();
	}

	private static String mariadbUrl(MariaDBContainer container, String database) {
		return "jdbc:mariadb://" + container.getHost() + ":" + container.getFirstMappedPort()
				+ "/" + database
				+ "?connectTimeout=" + CONNECT_TIMEOUT.toMillis()
				+ "&socketTimeout=" + SOCKET_TIMEOUT.toMillis();
	}

	private static void execute(String url, String username, String password, String... statements) {
		try (Connection connection = DriverManager.getConnection(url, username, password);
		     Statement statement = connection.createStatement()) {
			for (String sql : statements) statement.execute(sql);
		} catch (SQLException exception) {
			throw new IllegalStateException("Could not prepare a test database at " + url, exception);
		}
	}

	private static void register(DynamicPropertyRegistry registry, DatabaseType type, String url, String username, String password) {
		registry.add("test.database.type", type::name);
		registry.add("test.database.url", () -> url);
		registry.add("test.database.username", () -> username);
		registry.add("test.database.password", () -> password);
	}

	// Started on first use, so only by a test that runs on PostgreSQL; Testcontainers stops it with the test run.
	private static final class Postgresql {
		private static final PostgreSQLContainer CONTAINER = start(new PostgreSQLContainer("postgres:18.1"));
	}

	// Started on first use, so only by a test that runs on MariaDB; Testcontainers stops it with the test run.
	private static final class Mariadb {
		private static final MariaDBContainer CONTAINER = start(new MariaDBContainer("mariadb:11.8"));
	}

	private static <C extends Startable> C start(C container) {
		container.start();

		return container;
	}
}
