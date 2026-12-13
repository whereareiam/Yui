package me.whereareiam.yui.feeds.source.rss;

import me.whereareiam.yui.api.config.PluginConfigProvider;
import me.whereareiam.yui.feeds.source.rss.model.RssSettings;
import org.springframework.stereotype.Component;

/**
 * Reads {@code settings.yml}.
 */
@Component
public class RssSettingsProvider extends PluginConfigProvider<RssSettings> {
	@Override
	protected RssSettings load() {
		return read("settings", new RssSettings());
	}

	@Override
	public Class<RssSettings> getObjectType() {
		return RssSettings.class;
	}
}
