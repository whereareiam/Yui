package me.whereareiam.yui.adapter.database.server.adapter;

import me.whereareiam.chassis.ExtensionContext;
import me.whereareiam.chassis.model.ExtensionDescriptor;
import me.whereareiam.chassis.model.Version;
import me.whereareiam.yui.adapter.database.Migrations;
import me.whereareiam.yui.adapter.database.TestDatabases;
import me.whereareiam.yui.adapter.database.server.TestServer;
import me.whereareiam.yui.api.type.DatabaseType;
import org.example.tables.GreetingTables;
import org.example.tables.WordEraser;
import org.example.tables.entity.WordEntity;
import org.example.tables.repository.WordRepository;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import javax.sql.DataSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * A plugin's tables, opened the way {@code @Tables} opens them: a plugin context beneath Yui's, with its own
 * migrations, written once with Yui's placeholders, its history table, entities and repositories over Yui's database,
 * once on each database Yui supports.
 */
@Tag("integration")
class PluginDatabaseAdapterIntegrationTest {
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
		@Autowired
		private ApplicationContext yui;

		@Autowired
		private DataSource dataSource;

		@Autowired
		private DatabaseType databaseType;

		@Autowired
		private PluginDatabaseAdapter adapter;

		@Test
		void aPluginWithTables_MigratesItsOwnAndUsesThemThroughItsRepositories() {
			Instant added = Instant.now().truncatedTo(ChronoUnit.SECONDS);
			try (AnnotationConfigApplicationContext plugin = plugin("greeting")) {
				WordRepository words = plugin.getBean(WordRepository.class);
				words.save(new WordEntity(1L, "Hello", added));

				WordEntity word = words.findById(1L).orElseThrow();
				assertEquals("Hello", word.getWord());
				assertEquals(added, word.getAddedAt());
			}

			String current = Migrations.flyway(getClass().getClassLoader(), dataSource, databaseType, "db/migration/greeting/")
					.table("greeting_schema_history")
					.load()
					.info()
					.current()
					.getVersion()
					.getVersion();
			assertEquals("1", current);
		}

		@Test
		void aPluginsTransactionalMethod_RunsInATransaction() {
			try (AnnotationConfigApplicationContext plugin = plugin("greeting")) {
				WordRepository words = plugin.getBean(WordRepository.class);
				words.save(new WordEntity(2L, "Bye", Instant.now()));

				plugin.getBean(WordEraser.class).accept("Bye");

				assertTrue(words.findById(2L).isEmpty());
			}
		}

		@Test
		void aPluginWithoutMigrations_DoesNotOpen() {
			ClassLoader loader = getClass().getClassLoader();

			IllegalStateException failure = assertThrows(IllegalStateException.class,
					() -> adapter.open("silent", loader, "db/migration/silent/", "org.example.tables.entity"));
			assertTrue(failure.getMessage().contains("no migrations"));
		}

		private AnnotationConfigApplicationContext plugin(String id) {
			ExtensionContext extension = mock(ExtensionContext.class);
			ExtensionDescriptor descriptor = ExtensionDescriptor.builder()
					.id(id)
					.name(id)
					.version(Version.of(1, 0, 0))
					.main(GreetingTables.class.getName())
					.authors(List.of())
					.requires(Map.of())
					.build();
			when(extension.descriptor()).thenReturn(descriptor);

			AnnotationConfigApplicationContext plugin = new AnnotationConfigApplicationContext();
			plugin.setParent(yui);
			plugin.getBeanFactory().registerSingleton("extension", extension);
			plugin.register(GreetingTables.class);
			plugin.refresh();

			return plugin;
		}
	}
}
