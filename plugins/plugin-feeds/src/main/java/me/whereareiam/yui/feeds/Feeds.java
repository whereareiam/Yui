package me.whereareiam.yui.feeds;

import lombok.RequiredArgsConstructor;
import me.whereareiam.chassis.ExtensionContext;
import me.whereareiam.yui.api.persistence.Tables;
import me.whereareiam.yui.api.plugin.Plugin;
import me.whereareiam.yui.api.plugin.YuiPlugin;
import me.whereareiam.yui.feeds.route.Routes;
import org.springframework.beans.factory.ObjectProvider;

/**
 * Feeds, a plugin of Yui: posts what happens at outside services into channels. Its sources are plugins of their own,
 * {@code feeds-github}, {@code feeds-forgejo}, {@code feeds-modrinth} and {@code feeds-rss}, which hand it events
 * through {@link me.whereareiam.yui.feeds.api.FeedPublisher}; its folder {@code plugins/feeds/} holds
 * {@code settings.yml} and {@code routes/}, the routes that decide which channel posts which events.
 */
@Plugin
@Tables
@RequiredArgsConstructor
public class Feeds implements YuiPlugin {
	/**
	 * The plugin's id, as {@code yui-plugin.yml} has it.
	 */
	public static final String ID = "feeds";

	private final ObjectProvider<Routes> routes;

	@Override
	public void enable(ExtensionContext context) {
		routes.getObject().start();
	}

	@Override
	public void disable() {
		routes.getObject().stop();
	}
}
