package me.whereareiam.yui.adapter.database.server;

import me.whereareiam.yui.adapter.database.SchemaDataSource;
import me.whereareiam.yui.installation.api.model.Server;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import javax.sql.DataSource;

/**
 * Where a server's tables are: the host's own server in the database's own schema, each other in one named after its
 * id.
 */
@Configuration
public class ServerSchemaConfiguration {
	/**
	 * The name under which a server's context is handed the database's own schema.
	 */
	public static final String OWN_SCHEMA = "ownSchema";

	@Bean
	@Primary
	public DataSource dataSource(@Qualifier(OWN_SCHEMA) @NotNull SchemaDataSource own, @NotNull Server server) {
		return server.isHost() ? own : own.sibling("server_" + server.getId());
	}
}
