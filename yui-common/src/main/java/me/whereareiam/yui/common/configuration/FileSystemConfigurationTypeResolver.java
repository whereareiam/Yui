package me.whereareiam.yui.common.configuration;

import me.whereareiam.yui.api.config.ConfigurationTypeResolver;
import me.whereareiam.yui.api.type.ConfigurationType;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

/**
 * Tells the format of Yui's configuration files from the one its settings are written in: {@code settings.yml} is
 * YAML, {@code settings.json} JSON. A data folder without settings is a new one, and Yui writes its files in YAML. A
 * folder with both is refused, as Yui cannot tell which the installation means.
 */
@Service
public class FileSystemConfigurationTypeResolver implements ConfigurationTypeResolver {
	private static final String SETTINGS = "settings";

	private final Path dataPath;

	@Autowired
	public FileSystemConfigurationTypeResolver(@NotNull @Qualifier("dataPath") Path dataPath) {
		this.dataPath = dataPath;
	}

	@Override
	public @NotNull ConfigurationType getConfigurationType() {
		List<ConfigurationType> written = Arrays.stream(ConfigurationType.values())
				.filter(type -> Files.isRegularFile(dataPath.resolve(SETTINGS + type.getExtension())))
				.toList();
		if (written.size() > 1)
			throw new IllegalStateException(dataPath + " holds settings in more than one format: " + written + "; keep one");

		return written.isEmpty() ? ConfigurationType.YAML : written.getFirst();
	}
}
