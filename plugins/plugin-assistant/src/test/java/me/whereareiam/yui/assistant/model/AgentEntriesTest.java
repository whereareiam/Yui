package me.whereareiam.yui.assistant.model;

import me.whereareiam.parley.type.ScopeKind;
import me.whereareiam.yui.assistant.model.config.agent.AgentEntry;
import me.whereareiam.yui.assistant.type.AgentMode;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AgentEntriesTest {
	@Test
	void theAgentsOfSeveralFiles_StandInTheFilesOrder() {
		Map<String, Map<String, AgentEntry>> files = new LinkedHashMap<>();
		files.put("chat", Map.of("chatty", new AgentEntry()));
		files.put("help/forum", Map.of("helper", new AgentEntry()));

		assertEquals(List.of("chatty", "helper"), List.copyOf(new AgentEntries(files).getAgents().keySet()));
	}

	@Test
	void aHelpAgent_SeesItsThreadAndAChatAgentItsChannel() {
		AgentEntry help = new AgentEntry();
		help.setMode(AgentMode.HELP);
		AgentEntry chat = new AgentEntry();

		assertEquals(ScopeKind.THREAD, help.getScope());
		assertEquals(ScopeKind.CHANNEL, chat.getScope());
		assertEquals(1500, help.getMaxReply());
		assertEquals(400, chat.getMaxReply());
	}
}
