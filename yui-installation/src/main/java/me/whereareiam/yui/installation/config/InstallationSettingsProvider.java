package me.whereareiam.yui.installation.config;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.config.ConfigPath;
import me.whereareiam.yui.api.config.ConfigProvider;
import me.whereareiam.yui.api.config.ConfigReader;
import me.whereareiam.yui.installation.api.model.config.InstallationSettings;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

/**
 * Reads what {@code settings.yml} says about the installation. A setting the file leaves out takes the value of
 * {@link InstallationSettingsTemplate}.
 */
@Component
@RequiredArgsConstructor
public class InstallationSettingsProvider extends ConfigProvider<InstallationSettings> {
	private final @NotNull ConfigPath files;
	private final @NotNull ConfigReader reader;
	private final @NotNull InstallationSettingsTemplate template;

	@Override
	protected @NotNull InstallationSettings load() {
		return reader.read(files.resolve("settings"), template.supply(new InstallationSettings()));
	}

	@Override
	public Class<InstallationSettings> getObjectType() {
		return InstallationSettings.class;
	}
}
