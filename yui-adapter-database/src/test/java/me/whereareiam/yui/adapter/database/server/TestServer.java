package me.whereareiam.yui.adapter.database.server;

import me.whereareiam.yui.adapter.database.TestDatabaseConfiguration;
import me.whereareiam.yui.api.config.ConfigPath;
import me.whereareiam.yui.installation.api.model.Server;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Import;

import java.nio.file.Path;

/**
 * The persistence of one server, as Yui has it, on a test's database: a server other than the host's own, so the tests
 * also hold in a schema that Yui made for it.
 */
@SpringBootConfiguration
@Import(TestDatabaseConfiguration.class)
@ComponentScan
public class TestServer {
	@Bean
	public Server server() {
		return Server.builder().id(42).name("test").files(ConfigPath.of(Path.of("."))).data(Path.of(".")).build();
	}
}
