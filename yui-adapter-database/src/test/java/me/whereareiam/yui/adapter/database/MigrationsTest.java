package me.whereareiam.yui.adapter.database;

import me.whereareiam.yui.api.persistence.MigrationLayout;
import me.whereareiam.yui.api.type.DatabaseType;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MigrationsTest {
	@Test
	void eachDatabase_SpellsEveryPlaceholder() {
		Set<String> names = Migrations.placeholders(DatabaseType.H2).keySet();

		for (DatabaseType database : DatabaseType.values()) assertEquals(names, Migrations.placeholders(database).keySet());
		assertEquals("DATETIME(6)", Migrations.placeholders(DatabaseType.MARIADB).get("timestamp"));
	}

	@Test
	void yuisMigrations_AreWrittenOnce() {
		MigrationLayout.check(PersistenceConfiguration.MIGRATIONS, Set.of("1", "2"));
	}
}
