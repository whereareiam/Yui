package me.whereareiam.yui.common.panel.config;

import me.whereareiam.yui.api.config.ConfigReader;
import me.whereareiam.yui.common.config.provider.DefaultConfigProvider;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Component;

/**
 * Reads every file under {@code panels/}, in any folders, each a map of panels by name. A panel's name is an id and
 * unique across the files; a name or path that is not, and a panel that does not fit, stop the read with its file.
 * Without the folder Yui keeps no panel of its own.
 */
@Component
@DependsOn("atlasProvider")
public class PanelsProvider extends DefaultConfigProvider<PanelFiles> {
	@Autowired
	private ConfigReader reader;

	@Override
	protected @NotNull PanelFiles load() {
		return new PanelFiles(reader.readFolder(folder().resolve("panels"), PanelSettings.class, ConfigReader.Uniqueness.ACROSS_FILES));
	}

	@Override
	public Class<PanelFiles> getObjectType() {
		return PanelFiles.class;
	}
}
