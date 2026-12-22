package me.whereareiam.yui.feeds.source.forgejo;

import me.whereareiam.yui.api.plugin.Plugin;
import me.whereareiam.yui.api.plugin.YuiPlugin;

/**
 * Forgejo for Feeds, a plugin of Yui: receives a Forgejo instance's webhooks, at {@code /webhooks/<server>/feeds-forgejo},
 * checks them against the webhook secret in {@code plugins/feeds-forgejo/settings.yml} and hands Feeds what they tell.
 */
@Plugin
public class ForgejoFeed implements YuiPlugin {
	/**
	 * The plugin's id, as {@code yui-plugin.yml} has it.
	 */
	public static final String ID = "feeds-forgejo";
}
