package me.whereareiam.yui.feeds.source.github;

import me.whereareiam.yui.api.plugin.Plugin;
import me.whereareiam.yui.api.plugin.YuiPlugin;

/**
 * GitHub for Feeds, a plugin of Yui: receives the webhooks of a GitHub App, at {@code /webhooks/<server>/feeds-github}, checks
 * them against the App's webhook secret in {@code plugins/feeds-github/settings.yml} and hands Feeds what they tell.
 */
@Plugin
public class GitHubFeed implements YuiPlugin {
	/**
	 * The plugin's id, as {@code yui-plugin.yml} has it.
	 */
	public static final String ID = "feeds-github";
}
