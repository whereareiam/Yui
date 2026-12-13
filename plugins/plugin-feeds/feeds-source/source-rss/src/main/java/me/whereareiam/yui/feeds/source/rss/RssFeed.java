package me.whereareiam.yui.feeds.source.rss;

import lombok.RequiredArgsConstructor;
import me.whereareiam.chassis.ExtensionContext;
import me.whereareiam.yui.api.persistence.Tables;
import me.whereareiam.yui.api.plugin.Plugin;
import me.whereareiam.yui.api.plugin.YuiPlugin;
import org.springframework.beans.factory.ObjectProvider;

/**
 * RSS for Feeds, a plugin of Yui: polls the RSS and Atom feeds of {@code plugins/feeds-rss/settings.yml} for new
 * entries and hands each to Feeds.
 */
@Plugin
@Tables
@RequiredArgsConstructor
public class RssFeed implements YuiPlugin {
	/**
	 * The plugin's id, as {@code yui-plugin.yml} has it.
	 */
	public static final String ID = "feeds-rss";

	private final ObjectProvider<RssPoller> poller;

	@Override
	public void enable(ExtensionContext context) {
		poller.getObject().start();
	}
}
