package me.whereareiam.yui.feeds.source.forgejo;

import me.whereareiam.yui.api.config.PluginConfigProvider;
import me.whereareiam.yui.feeds.source.forgejo.model.ForgejoSettings;
import org.springframework.stereotype.Component;

/**
 * Reads {@code settings.yml}.
 */
@Component
public class ForgejoSettingsProvider extends PluginConfigProvider<ForgejoSettings> {
	@Override
	protected ForgejoSettings load() {
		return read("settings", new ForgejoSettings());
	}

	@Override
	public Class<ForgejoSettings> getObjectType() {
		return ForgejoSettings.class;
	}
}
