package me.whereareiam.yui.installation.config;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.config.ConfigPath;
import me.whereareiam.yui.api.config.ConfigProvider;
import me.whereareiam.yui.api.config.ConfigReader;
import me.whereareiam.yui.api.model.config.persistence.Persistence;
import me.whereareiam.yui.api.type.DatabaseType;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

/**
 * Reads {@code persistence.yml}. Its {@code type} picks which shape the file is bound to, so the defaults are those
 * of the database it names; without a file, Yui keeps its data in H2.
 */
@Component
@RequiredArgsConstructor
public class PersistenceProvider extends ConfigProvider<Persistence> {
	private static final String FILE = "persistence";

	private final @NotNull ConfigPath files;
	private final @NotNull ConfigReader reader;
	private final @NotNull PersistenceTemplate template;

	@Override
	protected @NotNull Persistence load() {
		return reader.read(files.resolve(FILE), template.supply(type()));
	}

	private DatabaseType type() {
		JsonNode type = reader.readMap(files.resolve(FILE), JsonNode.class).get("type");
		if (type == null) return DatabaseType.H2;

		try {
			return DatabaseType.valueOf(type.asText());
		} catch (IllegalArgumentException exception) {
			throw new IllegalStateException("persistence.yml: type is H2, POSTGRESQL or MARIADB, not " + type.asText(), exception);
		}
	}

	@Override
	public Class<Persistence> getObjectType() {
		return Persistence.class;
	}
}
