package me.whereareiam.yui.feeds.source.modrinth;

import lombok.RequiredArgsConstructor;
import me.whereareiam.chassis.ExtensionContext;
import me.whereareiam.yui.api.persistence.Tables;
import me.whereareiam.yui.api.plugin.Plugin;
import me.whereareiam.yui.api.plugin.YuiPlugin;
import org.springframework.beans.factory.ObjectProvider;

/**
 * Modrinth for Feeds, a plugin of Yui: polls the projects of {@code plugins/feeds-modrinth/settings.yml} for new
 * versions and hands Feeds each as a release.
 */
@Plugin
@Tables
@RequiredArgsConstructor
public class ModrinthFeed implements YuiPlugin {
	/**
	 * The plugin's id, as {@code yui-plugin.yml} has it.
	 */
	public static final String ID = "feeds-modrinth";

	private final ObjectProvider<ModrinthPoller> poller;

	@Override
	public void enable(ExtensionContext context) {
		poller.getObject().start();
	}
}
