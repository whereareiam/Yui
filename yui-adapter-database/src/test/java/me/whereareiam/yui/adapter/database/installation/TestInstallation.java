package me.whereareiam.yui.adapter.database.installation;

import me.whereareiam.yui.adapter.database.TestDatabaseConfiguration;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;

/**
 * The installation's persistence, as Yui has it, on a test's database.
 */
@SpringBootConfiguration
@Import(TestDatabaseConfiguration.class)
@ComponentScan(excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = DatabaseConfiguration.class))
public class TestInstallation {
}
