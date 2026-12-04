package me.whereareiam.yui.common.config;

import me.whereareiam.yui.api.config.ConfigurationTypeResolver;
import me.whereareiam.yui.api.type.ConfigurationType;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Tells the format of Yui's configuration files from a marker file in the data folder, named {@code type=yaml} or
 * {@code type=json}. A folder without one gets {@code type=YAML} and is read as YAML; the providers read their files
 * in the format this resolver gives.
 */
@Service
public class FileSystemConfigurationTypeResolver implements ConfigurationTypeResolver {
	private final Path dataPath;

	@Autowired
	public FileSystemConfigurationTypeResolver(@NotNull @Qualifier("dataPath") Path dataPath) {
		this.dataPath = dataPath;
	}

	@Override
	public ConfigurationType getConfigurationType() {
		try (Stream<Path> paths = Files.list(dataPath)) {
			Optional<Path> configFile = paths
					.filter(Files::isRegularFile)
					.filter(p -> p.getFileName().toString().startsWith("type="))
					.findFirst();

			if (configFile.isPresent()) {
				String[] parts = configFile.get().getFileName().toString().split("=", 2);
				return ConfigurationType.fromWord(parts[1]);
			} else {
				Files.createFile(dataPath.resolve("type=YAML"));
				return ConfigurationType.YAML;
			}
		} catch (IOException e) {
			throw new RuntimeException("Failed to get configuration type", e);
		}
	}
}
