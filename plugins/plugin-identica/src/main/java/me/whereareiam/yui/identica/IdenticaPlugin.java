package me.whereareiam.yui.identica;

import lombok.RequiredArgsConstructor;
import me.whereareiam.chassis.ExtensionContext;
import me.whereareiam.yui.api.persistence.Tables;
import me.whereareiam.yui.api.plugin.Plugin;
import me.whereareiam.yui.api.plugin.YuiPlugin;
import me.whereareiam.yui.identica.link.LinkSync;
import me.whereareiam.yui.identica.link.NetworkPanels;
import me.whereareiam.yui.identica.login.LoginQuestions;
import org.springframework.beans.factory.ObjectProvider;

/**
 * Identica, a plugin of Yui: connects Minecraft networks that run Identica to a server. Members link their accounts,
 * see and control them, answer whether a login is theirs, and hear of new logins.
 * Identica alone keeps who is linked and decides what a member may do; this plugin asks and shows. Its folder
 * {@code plugins/identica/} holds {@code settings.yml} and {@code messages/}.
 */
@Plugin
@Tables
@RequiredArgsConstructor
public class IdenticaPlugin implements YuiPlugin {
	/**
	 * The plugin's id, as {@code yui-plugin.yml} has it.
	 */
	public static final String ID = "identica";

	private final ObjectProvider<LoginQuestions> questions;
	private final ObjectProvider<LinkSync> links;
	private final ObjectProvider<NetworkPanels> panels;

	@Override
	public void enable(ExtensionContext context) {
		questions.getObject().resume();
		links.getObject().start();
		panels.getObject().keep();
	}
}
