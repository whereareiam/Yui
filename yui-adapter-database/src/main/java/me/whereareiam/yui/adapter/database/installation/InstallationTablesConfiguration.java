package me.whereareiam.yui.adapter.database.installation;

import jakarta.persistence.EntityManagerFactory;
import me.whereareiam.yui.adapter.database.Migrations;
import me.whereareiam.yui.adapter.database.SchemaDataSource;
import me.whereareiam.yui.api.type.DatabaseType;
import me.whereareiam.yui.installation.api.Installation;
import org.flywaydb.core.Flyway;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;
import org.springframework.boot.jdbc.autoconfigure.DataSourceTransactionManagerAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;

import java.util.Map;

/**
 * The tables of the installation, in the database's own schema: what Yui knows about people wherever they meet it,
 * and which server a direct message belongs to. Flyway brings the schema up to date and Hibernate only checks it.
 */
@Configuration
@EnableJpaRepositories(transactionManagerRef = Installation.TRANSACTIONS)
@EnableAutoConfiguration(exclude = {
		DataSourceAutoConfiguration.class,
		HibernateJpaAutoConfiguration.class,
		DataSourceTransactionManagerAutoConfiguration.class
})
public class InstallationTablesConfiguration {
	@Bean(initMethod = "migrate")
	public Flyway flyway(SchemaDataSource schema, DatabaseType databaseType) {
		return Migrations.yui(schema, databaseType);
	}

	// Takes the migrated Flyway so that Hibernate validates the tables only once they are up to date.
	@Bean
	public LocalContainerEntityManagerFactoryBean entityManagerFactory(SchemaDataSource schema, Flyway flyway) {
		LocalContainerEntityManagerFactoryBean entityManagerFactory = new LocalContainerEntityManagerFactoryBean();
		entityManagerFactory.setDataSource(schema);
		entityManagerFactory.setPackagesToScan(getClass().getPackage().getName() + ".entity");
		entityManagerFactory.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
		entityManagerFactory.setJpaPropertyMap(Map.of("hibernate.hbm2ddl.auto", "validate"));

		return entityManagerFactory;
	}

	@Bean(Installation.TRANSACTIONS)
	public JpaTransactionManager transactions(EntityManagerFactory entityManagerFactory) {
		return new JpaTransactionManager(entityManagerFactory);
	}
}
