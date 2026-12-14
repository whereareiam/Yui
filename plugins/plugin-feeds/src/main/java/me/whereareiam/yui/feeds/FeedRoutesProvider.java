package me.whereareiam.yui.feeds;

import me.whereareiam.yui.api.config.ConfigReader.Uniqueness;
import me.whereareiam.yui.api.config.PluginConfigProvider;
import me.whereareiam.yui.feeds.model.FeedRoutes;
import me.whereareiam.yui.feeds.model.RouteSettings;
import org.springframework.stereotype.Component;

/**
 * Reads the routes from the files in {@code routes/} and its subfolders, each name taken once across them; without the
 * folder there are no routes and nothing is posted.
 */
@Component
public class FeedRoutesProvider extends PluginConfigProvider<FeedRoutes> {
	@Override
	protected FeedRoutes load() {
		return new FeedRoutes(readFolder("routes", RouteSettings.class, Uniqueness.ACROSS_FILES));
	}

	@Override
	public Class<FeedRoutes> getObjectType() {
		return FeedRoutes.class;
	}
}
