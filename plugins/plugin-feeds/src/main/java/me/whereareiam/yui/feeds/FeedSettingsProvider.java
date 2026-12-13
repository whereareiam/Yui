package me.whereareiam.yui.feeds;

import me.whereareiam.yui.api.config.PluginConfigProvider;
import me.whereareiam.yui.feeds.model.FeedSettings;
import org.springframework.stereotype.Component;

/**
 * Reads {@code settings.yml}.
 */
@Component
public class FeedSettingsProvider extends PluginConfigProvider<FeedSettings> {
	@Override
	protected FeedSettings load() {
		return read("settings", new FeedSettings());
	}

	@Override
	public Class<FeedSettings> getObjectType() {
		return FeedSettings.class;
	}
}
