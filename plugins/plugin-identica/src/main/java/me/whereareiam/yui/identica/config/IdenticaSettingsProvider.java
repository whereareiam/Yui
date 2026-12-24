package me.whereareiam.yui.identica.config;

import me.whereareiam.yui.api.config.PluginConfigProvider;
import org.springframework.stereotype.Component;

/**
 * Reads {@code settings.yml}.
 */
@Component
public class IdenticaSettingsProvider extends PluginConfigProvider<IdenticaSettings> {
	@Override
	protected IdenticaSettings load() {
		return read("settings", new IdenticaSettings());
	}

	@Override
	public Class<IdenticaSettings> getObjectType() {
		return IdenticaSettings.class;
	}
}
