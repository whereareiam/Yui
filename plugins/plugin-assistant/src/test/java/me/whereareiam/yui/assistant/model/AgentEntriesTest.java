package me.whereareiam.yui.assistant.model;

import me.whereareiam.parley.type.ScopeKind;
import me.whereareiam.yui.assistant.model.config.agent.AgentEntry;
import me.whereareiam.yui.assistant.type.AgentMode;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AgentEntriesTest {
	@Test
	void anAgentsName_HoldsOnlyLettersDigitsAndDashes() {
		AgentEntry entry = new AgentEntry();

		assertThrows(IllegalArgumentException.class, () -> new AgentEntries(Map.of("Help Bot", entry)));
		assertEquals(1, new AgentEntries(Map.of("help-bot", entry)).getAgents().size());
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
