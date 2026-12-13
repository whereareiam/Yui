package me.whereareiam.yui.assistant.tool.plugin;

import me.whereareiam.parley.exception.ToolArgumentException;
import me.whereareiam.parley.model.chat.ChatScope;
import me.whereareiam.parley.model.chat.Exchange;
import me.whereareiam.parley.model.chat.Speaker;
import me.whereareiam.parley.model.feature.Tool;
import me.whereareiam.parley.testing.TestArguments;
import me.whereareiam.yui.api.plugin.collection.PluginCollection;
import me.whereareiam.yui.assistant.api.AssistantTool;
import me.whereareiam.yui.assistant.api.exception.ToolMistakeException;
import me.whereareiam.yui.assistant.api.model.ToolCall;
import me.whereareiam.yui.assistant.api.model.ToolContext;
import me.whereareiam.yui.assistant.api.model.ToolParameter;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Message;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

class PluginToolsFeatureTest {
	private static final Exchange EXCHANGE = new Exchange("1", ChatScope.channel("1"), new Speaker("1", "Ann"), "open a ticket");

	private final PluginCollection<AssistantTool> registry = new PluginCollection<>(AssistantTool.class);
	private final ToolContext context = new ToolContext("helper", mock(Message.class), mock(Member.class));

	@Test
	void aPluginsTool_RunsWithTheMessageAndTheModelsArguments() {
		registry.register("tickets", List.of(new OpenTicket()));
		Tool tool = new PluginToolsFeature(List.of("tickets:open_ticket", "tickets:gone"), registry, context)
				.contribute(EXCHANGE).getTools().getFirst();

		assertEquals("tickets_open_ticket", tool.getSpecification().name());
		assertEquals("Opened for helper: crash", tool.getAction().run(new TestArguments(Map.of("subject", "crash"))));
		registry.unregister("tickets");
		assertEquals(List.of(), new PluginToolsFeature(List.of("tickets:open_ticket"), registry, context).contribute(EXCHANGE).getTools());
	}

	@Test
	void twoPluginsToolsOfOneName_AreToldApart() {
		registry.register("tickets", List.of(new OpenTicket()));
		registry.register("support", List.of(new OpenTicket()));

		List<Tool> tools = new PluginToolsFeature(List.of("tickets:open_ticket", "support:open_ticket"), registry, context)
				.contribute(EXCHANGE).getTools();

		List<String> names = tools.stream().map(tool -> tool.getSpecification().name()).toList();
		assertEquals(List.of("tickets_open_ticket", "support_open_ticket"), names);
	}

	@Test
	void aToolsMistake_IsAnsweredToTheModel() {
		registry.register("tickets", List.of(new OpenTicket()));
		Tool tool = new PluginToolsFeature(List.of("tickets:open_ticket"), registry, context).contribute(EXCHANGE).getTools().getFirst();

		assertThrows(ToolArgumentException.class, () -> tool.getAction().run(new TestArguments(Map.of("subject", " "))));
	}

	@Test
	void aPluginBringingTwoToolsOfOneName_IsRefused() {
		registry.register("tickets", List.of(new OpenTicket(), new OpenTicket()));

		assertThrows(IllegalStateException.class, () -> new PluginToolsFeature(List.of("tickets:open_ticket"), registry, context)
				.contribute(EXCHANGE));
	}

	private static final class OpenTicket implements AssistantTool {
		@Override
		public String name() {
			return "open_ticket";
		}

		@Override
		public String description() {
			return "Opens a ticket.";
		}

		@Override
		public List<ToolParameter> parameters() {
			return List.of(ToolParameter.text("subject", "What it is about"));
		}

		@Override
		public String run(ToolCall call) {
			String subject = call.getArguments().text("subject");
			if (subject.isBlank()) throw new ToolMistakeException("subject must not be empty.");

			return "Opened for " + call.getContext().getAgent() + ": " + subject;
		}
	}
}
