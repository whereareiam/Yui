package me.whereareiam.yui.common.configuration;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import me.whereareiam.configura.Configura;
import me.whereareiam.yui.api.config.ConfigId;
import me.whereareiam.yui.api.config.ConfigPath;
import me.whereareiam.yui.installation.api.SettingOrigins;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lays the files of a server over each other the way {@link Configura} does, sections and maps entry by entry and
 * every other value as a whole, and keeps the file of each setting instead of its value.
 */
@Component
@RequiredArgsConstructor
public class LayeredSettingOrigins implements SettingOrigins {
	// The servers' own folders, which lie in the shared one and are no part of another server's configuration.
	private static final String SERVERS = "servers";

	private final @NotNull ConfigPath files;
	private final @NotNull Configura configura;

	@Override
	public @NotNull Map<String, String> of(@NotNull String file) {
		List<String> segments = Arrays.asList(file.split("/", -1));
		if (!segments.stream().allMatch(ConfigId::isValid) || segments.getFirst().equals(SERVERS))
			throw new IllegalArgumentException(file + " is no path of a file: " + ConfigId.RULE);

		Path shared = files.getLayers().getFirst();
		Map<String, String> origins = new LinkedHashMap<>();
		for (Path layer : files.resolve(file).getLayers()) {
			String name = shared.relativize(layer).toString().replace(layer.getFileSystem().getSeparator(), "/");
			lay(origins, "", configura.readNode(List.of(layer)), name + configura.extension());
		}

		return origins;
	}

	private static void lay(Map<String, String> origins, String setting, JsonNode value, String file) {
		if (value.isObject()) {
			origins.remove(setting);
			value.properties().forEach(entry -> lay(origins, below(setting, entry.getKey()), entry.getValue(), file));
			return;
		}

		origins.keySet().removeIf(other -> other.equals(setting) || other.startsWith(setting + "."));
		if (!value.isNull()) origins.put(setting, file);
	}

	private static String below(String section, String key) {
		return section.isEmpty() ? key : section + "." + key;
	}
}
