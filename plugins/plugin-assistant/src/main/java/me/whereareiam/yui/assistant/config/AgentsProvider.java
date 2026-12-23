package me.whereareiam.yui.assistant.config;

import me.whereareiam.yui.api.config.ConfigReader.Uniqueness;
import me.whereareiam.yui.api.config.PluginConfigProvider;
import me.whereareiam.yui.assistant.agent.model.config.AgentEntry;
import me.whereareiam.yui.assistant.model.AgentEntries;
import org.springframework.stereotype.Component;

/**
 * Reads the agents from the files in {@code agents/}, each name taken once across them; without the folder there are
 * no agents.
 */
@Component
public class AgentsProvider extends PluginConfigProvider<AgentEntries> {
	@Override
	protected AgentEntries load() {
		return new AgentEntries(readFolder("agents", AgentEntry.class, Uniqueness.ACROSS_FILES));
	}

	@Override
	public Class<AgentEntries> getObjectType() {
		return AgentEntries.class;
	}
}
