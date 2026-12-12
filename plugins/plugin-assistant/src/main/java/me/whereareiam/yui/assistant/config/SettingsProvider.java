package me.whereareiam.yui.assistant.config;

import me.whereareiam.yui.api.config.PluginConfigProvider;
import me.whereareiam.yui.assistant.model.config.AssistantSettings;
import org.springframework.stereotype.Component;

/**
 * Reads {@code settings.yml}; without the file there are no providers, and no agent answers.
 */
@Component
public class SettingsProvider extends PluginConfigProvider<AssistantSettings> {
	@Override
	protected AssistantSettings load() {
		return read("settings", new AssistantSettings());
	}

	@Override
	public Class<AssistantSettings> getObjectType() {
		return AssistantSettings.class;
	}
}
