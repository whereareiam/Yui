package me.whereareiam.yui.installation.server;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.config.ConfigPath;
import me.whereareiam.yui.api.type.ConfigurationType;
import me.whereareiam.yui.common.configuration.ConfiguraConfiguration;
import me.whereareiam.yui.common.configuration.ConfiguraReader;
import me.whereareiam.yui.installation.config.InstallationSettingsProvider;
import me.whereareiam.yui.installation.config.InstallationSettingsTemplate;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * A {@code settings.yml} in a test's folder, read as Yui reads it.
 */
@RequiredArgsConstructor
final class SettingsFile {
	private final Path folder;

	InstallationSettingsProvider write(String yaml) {
		try {
			Files.writeString(folder.resolve("settings.yml"), yaml);
		} catch (IOException failure) {
			throw new UncheckedIOException(failure);
		}

		ConfiguraReader reader = new ConfiguraReader(ConfiguraConfiguration.build(ConfigurationType.YAML, () -> {
			throw new IllegalStateException("The installation's settings name nothing of a server");
		}));

		return new InstallationSettingsProvider(ConfigPath.of(folder), reader, new InstallationSettingsTemplate());
	}
}
