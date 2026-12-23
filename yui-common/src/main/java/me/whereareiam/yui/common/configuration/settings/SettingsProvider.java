package me.whereareiam.yui.common.configuration.settings;

import me.whereareiam.yui.api.model.config.Settings;
import me.whereareiam.yui.common.configuration.DefaultConfigProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Reads what {@code settings.yml} says about a server, the server's own file over the shared one. A setting neither
 * names takes the value of {@link SettingsTemplate}.
 */
@Component
public class SettingsProvider extends DefaultConfigProvider<Settings> {
	@Autowired
	private SettingsTemplate template;

	@Override
	protected Settings load() {
		return read("settings", template.supply(new Settings()));
	}

	@Override
	public Class<Settings> getObjectType() {
		return Settings.class;
	}
}
