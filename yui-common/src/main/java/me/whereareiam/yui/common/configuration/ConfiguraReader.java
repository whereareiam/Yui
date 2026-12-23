package me.whereareiam.yui.common.configuration;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import me.whereareiam.configura.Configura;
import me.whereareiam.yui.api.config.ConfigId;
import me.whereareiam.yui.api.config.ConfigPath;
import me.whereareiam.yui.api.config.ConfigReader;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Reads plugins' configuration through Yui's own Configura instance, so their files know Yui's value types.
 */
@Component
@RequiredArgsConstructor
public class ConfiguraReader implements ConfigReader {
	private final @NotNull Configura configura;

	@Override
	public <T> @NotNull T read(@NotNull ConfigPath file, @NotNull T defaults) {
		return configura.merge(file.getLayers(), defaults);
	}

	@Override
	public <V> @NotNull Map<String, V> readMap(@NotNull ConfigPath file, @NotNull Class<V> value) {
		Map<String, V> entries = new LinkedHashMap<>();
		configura.readNode(file.getLayers())
				.properties()
				.stream()
				.filter(entry -> !entry.getValue().isNull())
				.forEach(entry -> entries.put(entry.getKey(), convert(entry.getKey(), entry.getValue(), value)));

		return entries;
	}

	@Override
	public <V> @NotNull Map<String, Map<String, V>> readFolder(
			@NotNull ConfigPath folder,
			@NotNull Class<V> value,
			@NotNull Uniqueness uniqueness
	) {
		Map<String, Map<String, V>> files = new LinkedHashMap<>();
		Map<String, String> taken = new HashMap<>();
		for (String path : paths(folder)) {
			String where = folder.name() + "/" + path;
			for (String segment : path.split("/")) id(segment, "The path " + where);

			Map<String, V> entries = readFile(folder.resolve(path), value, where);
			for (String name : entries.keySet()) {
				id(name, "The entry " + name + " of " + where);
				String other = uniqueness == Uniqueness.ACROSS_FILES ? taken.putIfAbsent(name, where) : null;
				if (other != null) throw new IllegalArgumentException("The entry " + name + " is in " + other + " and " + where);
			}

			files.put(path, entries);
		}

		return files;
	}

	// A file of the folder, an entry that does not fit named by the file it is in.
	private <V> Map<String, V> readFile(ConfigPath file, Class<V> value, String where) {
		try {
			return readMap(file, value);
		} catch (IllegalArgumentException problem) {
			throw new IllegalArgumentException(where + ": " + problem.getMessage(), problem);
		}
	}

	@Override
	public <T> @NotNull Map<String, T> readFiles(@NotNull ConfigPath folder, @NotNull Supplier<T> defaults) {
		Map<String, T> files = new LinkedHashMap<>();
		for (String path : paths(folder)) {
			for (String segment : path.split("/")) id(segment, "The path " + folder.name() + "/" + path);

			files.put(path, read(folder.resolve(path), defaults.get()));
		}

		return files;
	}

	// Each file's path inside the folder, without extension and with /, sorted.
	private List<String> paths(ConfigPath folder) {
		String extension = configura.extension();

		return ConfigFolder.files(folder, extension).stream()
				.map(path -> path.substring(0, path.length() - extension.length()))
				.sorted()
				.toList();
	}

	private static void id(String value, String what) {
		if (!ConfigId.isValid(value)) throw new IllegalArgumentException(what + " is no id: " + ConfigId.RULE);
	}

	private <V> V convert(String key, JsonNode node, Class<V> value) {
		try {
			return configura.mapper().treeToValue(node, value);
		} catch (JsonProcessingException exception) {
			String problem = "The entry " + key + " does not fit " + value.getSimpleName() + ": " + exception.getOriginalMessage();
			throw new IllegalArgumentException(problem, exception);
		}
	}

	@Override
	public <T> @NotNull T parse(@NotNull String yaml, @NotNull Class<T> type) {
		try {
			return configura.mapper().readValue(yaml, type);
		} catch (JsonProcessingException exception) {
			String problem = "The value does not fit " + type.getSimpleName() + ": " + exception.getOriginalMessage();
			throw new IllegalArgumentException(problem, exception);
		}
	}
}
