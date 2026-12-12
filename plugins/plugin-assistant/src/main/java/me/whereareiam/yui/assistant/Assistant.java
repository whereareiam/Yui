package me.whereareiam.yui.assistant;

import lombok.RequiredArgsConstructor;
import me.whereareiam.chassis.ExtensionContext;
import me.whereareiam.yui.api.persistence.Tables;
import me.whereareiam.yui.api.plugin.Plugin;
import me.whereareiam.yui.api.plugin.YuiPlugin;
import me.whereareiam.yui.assistant.agent.AgentRoster;
import org.springframework.beans.factory.ObjectProvider;

/**
 * Assistant, a plugin of Yui: AI agents, built on Parley, that answer new posts in help channels from given knowledge
 * and talk in chat channels when addressed. Its folder {@code plugins/assistant/} holds {@code settings.yml} (the
 * providers and chains), {@code agents.yml} (the agents), {@code commands.yml}, the agents' notes in {@code notes/}
 * and their prepared knowledge in {@code sandbox/}.
 */
@Plugin
@Tables
@RequiredArgsConstructor
public class Assistant implements YuiPlugin {
	/**
	 * The plugin's id, as {@code yui-plugin.yml} has it.
	 */
	public static final String ID = "assistant";

	private final ObjectProvider<AgentRoster> roster;

	@Override
	public void enable(ExtensionContext context) {
		roster.getObject().start(context.dataFolder());
	}
}
