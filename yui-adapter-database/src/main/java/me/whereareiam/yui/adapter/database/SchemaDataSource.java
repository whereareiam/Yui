package me.whereareiam.yui.adapter.database;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.type.DatabaseType;
import org.jetbrains.annotations.NotNull;
import org.springframework.jdbc.datasource.AbstractDataSource;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Locale;
import javax.sql.DataSource;

/**
 * One schema of Yui's database. Every server has its tables in a schema of its own, all of them over one pool: a
 * connection is put into the schema each time it is taken, so it never matters whose it was before. The database's
 * own schema, the one a connection starts in, holds what belongs to the installation and the host's own server.
 */
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public final class SchemaDataSource extends AbstractDataSource {
	private final @NotNull DataSource pool;
	private final @NotNull DatabaseType database;
	private final @NotNull String schema;

	/**
	 * @param pool     the connections to the database, each still in the schema it starts in
	 * @param database which database it is
	 * @return the database's own schema
	 * @throws IllegalStateException when the database cannot be reached
	 */
	public static @NotNull SchemaDataSource own(@NotNull DataSource pool, @NotNull DatabaseType database) {
		try (Connection connection = pool.getConnection()) {
			String schema = database == DatabaseType.MARIADB ? connection.getCatalog() : connection.getSchema();

			return new SchemaDataSource(pool, database, schema);
		} catch (SQLException exception) {
			throw new IllegalStateException("Yui cannot reach its database", exception);
		}
	}

	/**
	 * This schema once more, for tables with transactions of their own. Spring keeps a transaction's connection by the data
	 * source it is of, and refuses a transaction of another manager over the same one meanwhile; over two data sources each
	 * has its own connection, as with two schemas.
	 *
	 * @return the same schema over the same pool, as a data source of its own
	 */
	public @NotNull SchemaDataSource again() {
		return new SchemaDataSource(pool, database, schema);
	}

	/**
	 * Another schema of the same database, made when it is missing. In MariaDB, where a schema is a database that every
	 * user of the server sees, its name starts with the name of Yui's own.
	 *
	 * @param name the schema's name, of lower-case letters, digits and {@code _}
	 * @return the schema
	 * @throws IllegalStateException when Yui's user may not make it
	 */
	public @NotNull SchemaDataSource sibling(@NotNull String name) {
		String sibling = named(name);
		try (Connection connection = getConnection(); Statement statement = connection.createStatement()) {
			statement.execute("CREATE SCHEMA IF NOT EXISTS " + quoted(sibling));
		} catch (SQLException exception) {
			throw new IllegalStateException("Yui's database user cannot make the schema " + sibling, exception);
		}

		return new SchemaDataSource(pool, database, sibling);
	}

	@Override
	public Connection getConnection() throws SQLException {
		return entered(pool.getConnection());
	}

	@Override
	public Connection getConnection(String username, String password) throws SQLException {
		return entered(pool.getConnection(username, password));
	}

	// H2 looks for its own tables in a schema whose name is in upper case, as it writes one without quotes.
	private String named(String name) {
		return switch (database) {
			case H2 -> name.toUpperCase(Locale.ROOT);
			case POSTGRESQL -> name;
			case MARIADB -> schema + "_" + name;
		};
	}

	private String quoted(String name) {
		return database == DatabaseType.MARIADB ? "`" + name + "`" : "\"" + name + "\"";
	}

	// MariaDB calls a schema a database, and JDBC reaches it as the catalog.
	private Connection entered(Connection connection) throws SQLException {
		try {
			if (database == DatabaseType.MARIADB) connection.setCatalog(schema);
			else connection.setSchema(schema);

			return connection;
		} catch (SQLException exception) {
			connection.close();
			throw exception;
		}
	}
}
