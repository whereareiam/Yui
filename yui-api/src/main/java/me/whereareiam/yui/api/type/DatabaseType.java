package me.whereareiam.yui.api.type;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * The database Yui stores its data in, chosen in the settings.
 */
@Getter
@RequiredArgsConstructor
public enum DatabaseType {
	/**
	 * An H2 database in a file in Yui's data folder. Needs no server.
	 */
	H2("h2"),

	/**
	 * A PostgreSQL server.
	 */
	POSTGRESQL("postgresql"),

	/**
	 * A MariaDB server.
	 */
	MARIADB("mariadb");

	/**
	 * The database's word: how JDBC names it ({@code jdbc:<scheme>:}), and the folder that holds the migrations written
	 * for it alone, Yui's and each plugin's.
	 */
	private final String scheme;
}
