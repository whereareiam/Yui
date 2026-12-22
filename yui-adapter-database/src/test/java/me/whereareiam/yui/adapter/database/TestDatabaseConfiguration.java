package me.whereareiam.yui.adapter.database;

import com.zaxxer.hikari.HikariDataSource;
import me.whereareiam.yui.adapter.database.server.ServerSchemaConfiguration;
import me.whereareiam.yui.api.type.DatabaseType;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

import javax.sql.DataSource;

/**
 * Stands in for the installation's {@code DatabaseConfiguration}: connects to the database a test names through the
 * {@code test.database.*} properties, which {@link TestDatabases} registers. {@code TestInstallation} and
 * {@code TestServer} add Yui's own persistence of either, its migrations and validation included.
 */
@Configuration
public class TestDatabaseConfiguration {
	@Bean
	public DatabaseType databaseType(Environment environment) {
		return DatabaseType.valueOf(environment.getRequiredProperty("test.database.type"));
	}

	@Bean(ServerSchemaConfiguration.OWN_SCHEMA)
	public SchemaDataSource ownSchema(@Qualifier("connectionPool") DataSource connectionPool, DatabaseType databaseType) {
		return SchemaDataSource.own(connectionPool, databaseType);
	}

	@Bean(destroyMethod = "close")
	public DataSource connectionPool(Environment environment) {
		HikariDataSource dataSource = new HikariDataSource();
		dataSource.setJdbcUrl(environment.getRequiredProperty("test.database.url"));
		dataSource.setUsername(environment.getRequiredProperty("test.database.username"));
		dataSource.setPassword(environment.getRequiredProperty("test.database.password"));
		dataSource.setMaximumPoolSize(4);
		dataSource.setConnectionTimeout(TestDatabases.CONNECTION_TIMEOUT.toMillis());

		return dataSource;
	}
}
