package me.whereareiam.yui.api.model.config.persistence;

import lombok.Getter;
import lombok.Setter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A PostgreSQL or MariaDB server. Without a {@code port}, the type's own is used: 5432 for PostgreSQL, 3306 for
 * MariaDB.
 *
 * <pre>{@code
 * type: POSTGRESQL
 * host: "postgres.yui.svc"
 * database: "yui"
 * username: "yui"
 * password: "${DATABASE_PASSWORD}"
 * }</pre>
 */
@Getter
@Setter
public final class ServerPersistence extends Persistence {
	private @NotNull String host;
	private @Nullable Integer port;
	private @NotNull String database;
	private @NotNull String username;
	private @Nullable String password;
}
