package me.whereareiam.yui.interests.config;

import me.whereareiam.yui.api.config.PluginConfigProvider;
import me.whereareiam.yui.interests.model.InterestsSettings;
import org.springframework.stereotype.Component;

/**
 * Reads {@code settings.yml}; without one, earlier members are left alone.
 */
@Component
public class SettingsProvider extends PluginConfigProvider<InterestsSettings> {
	@Override
	protected InterestsSettings load() {
		return read("settings", new InterestsSettings());
	}

	@Override
	public Class<InterestsSettings> getObjectType() {
		return InterestsSettings.class;
	}
}
