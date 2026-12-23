package me.whereareiam.yui.assistant.behaviour;

import me.whereareiam.parley.model.chat.ChatScope;
import me.whereareiam.parley.model.chat.Exchange;
import me.whereareiam.parley.model.chat.Speaker;
import me.whereareiam.yui.api.command.FixedCommandService;
import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.assistant.chat.ChatMessages;
import net.dv8tion.jda.api.entities.Message;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CommandsFeatureTest {
	private final Message message = ChatMessages.message(10L, ChatMessages.text("100"), 2L, "what is /migrate?", false);

	@Test
	void anAgent_KnowsEachCommandAndWhetherTheMemberMayUseIt() {
		FixedCommandService commands = new FixedCommandService().with("migrate", true).with("ticket", false);

		assertEquals(List.of(CommandsFeature.INTRODUCTION
				+ "\n- /migrate: commands.migrate.description"
				+ "\n- /ticket: commands.ticket.description (the member who wrote the last message may not use it)"), told(commands));
	}

	@Test
	void withoutCommands_AnAgentIsToldNothing() {
		assertEquals(List.of(), told(new FixedCommandService()));
	}

	private List<String> told(FixedCommandService commands) {
		Exchange exchange = new Exchange("10", ChatScope.channel("100"), new Speaker("2", "Ann"), "what is /migrate?", List.of());

		return CommandsFeature.of(commands, new KeyTextService(), message).join().contribute(exchange).getInstructions();
	}
}
