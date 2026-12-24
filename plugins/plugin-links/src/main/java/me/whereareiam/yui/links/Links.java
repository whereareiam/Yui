package me.whereareiam.yui.links;

import me.whereareiam.yui.api.plugin.Plugin;
import me.whereareiam.yui.api.plugin.YuiPlugin;

/**
 * Links, a plugin of Yui: other plugins let members link accounts, such as Identica those of Minecraft networks, and
 * Links does what is the same for all of them. It gives the condition {@code links:linked}, which roles and channels
 * follow, and brings the step {@code links} to Onboarding, which asks for the accounts. It has no settings of its own;
 * its folder {@code plugins/links/} holds {@code messages/}.
 */
@Plugin
public class Links implements YuiPlugin {
	/**
	 * The plugin's id, as {@code yui-plugin.yml} has it.
	 */
	public static final String ID = "links";
}
