package me.whereareiam.yui.rooms.config;

import me.whereareiam.yui.api.config.PluginConfigProvider;
import me.whereareiam.yui.rooms.model.RoomSettings;
import org.springframework.stereotype.Component;

/**
 * Reads {@code rooms.yml}.
 */
@Component
public class RoomSettingsProvider extends PluginConfigProvider<RoomSettings> {
	@Override
	protected RoomSettings load() {
		return read("rooms", RoomSettings.builder().build());
	}

	@Override
	public Class<RoomSettings> getObjectType() {
		return RoomSettings.class;
	}
}
