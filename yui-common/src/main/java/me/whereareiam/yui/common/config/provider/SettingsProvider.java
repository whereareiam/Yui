package me.whereareiam.yui.common.config.provider;

import me.whereareiam.yui.api.model.config.settings.Settings;
import me.whereareiam.yui.common.config.template.SettingsTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Reads {@code settings.yml}: the bot's token, the guild it serves, its intents, default locale and updater. A setting
 * the file leaves out takes the value of {@link SettingsTemplate}.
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
