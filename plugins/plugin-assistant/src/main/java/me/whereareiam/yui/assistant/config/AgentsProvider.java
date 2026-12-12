package me.whereareiam.yui.assistant.config;

import me.whereareiam.yui.api.config.PluginConfigProvider;
import me.whereareiam.yui.assistant.model.AgentEntries;
import me.whereareiam.yui.assistant.model.config.agent.AgentEntry;
import org.springframework.stereotype.Component;

/**
 * Reads {@code agents.yml}; without the file there are no agents.
 */
@Component
public class AgentsProvider extends PluginConfigProvider<AgentEntries> {
	@Override
	protected AgentEntries load() {
		return new AgentEntries(readMap("agents", AgentEntry.class));
	}

	@Override
	public Class<AgentEntries> getObjectType() {
		return AgentEntries.class;
	}
}
