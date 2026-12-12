package me.whereareiam.yui.tickets.config;

import me.whereareiam.yui.api.config.PluginConfigProvider;
import me.whereareiam.yui.tickets.model.TicketSettings;
import org.springframework.stereotype.Component;

/**
 * Reads {@code settings.yml}.
 */
@Component
public class SettingsProvider extends PluginConfigProvider<TicketSettings> {
	@Override
	protected TicketSettings load() {
		return read("settings", new TicketSettings());
	}

	@Override
	public Class<TicketSettings> getObjectType() {
		return TicketSettings.class;
	}
}
