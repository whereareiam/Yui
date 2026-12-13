package me.whereareiam.yui.feeds.source.modrinth;

import me.whereareiam.yui.api.config.PluginConfigProvider;
import me.whereareiam.yui.feeds.source.modrinth.model.ModrinthSettings;
import org.springframework.stereotype.Component;

/**
 * Reads {@code settings.yml}.
 */
@Component
public class ModrinthSettingsProvider extends PluginConfigProvider<ModrinthSettings> {
	@Override
	protected ModrinthSettings load() {
		return read("settings", new ModrinthSettings());
	}

	@Override
	public Class<ModrinthSettings> getObjectType() {
		return ModrinthSettings.class;
	}
}
