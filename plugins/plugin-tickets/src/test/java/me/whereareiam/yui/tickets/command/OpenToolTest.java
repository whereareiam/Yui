package me.whereareiam.yui.tickets.command;

import me.whereareiam.yui.api.exception.ConversationRefusedException;
import me.whereareiam.yui.api.message.PlainEmbeds;
import me.whereareiam.yui.api.plugin.optional.PluginScan;
import me.whereareiam.yui.api.service.RecordingAuditService;
import me.whereareiam.yui.assistant.api.exception.ToolMistakeException;
import me.whereareiam.yui.assistant.api.model.MappedToolArguments;
import me.whereareiam.yui.assistant.api.model.ToolCall;
import me.whereareiam.yui.assistant.api.model.ToolContext;
import me.whereareiam.yui.tickets.TicketsTestbed;
import me.whereareiam.yui.tickets.change.TicketAudit;
import me.whereareiam.yui.tickets.change.TicketOpening;
import me.whereareiam.yui.tickets.entity.TicketEntity;
import me.whereareiam.yui.tickets.ticket.TicketPlaces;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.unions.MessageChannelUnion;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OpenToolTest {
	private static final long AUTHOR = 1L;

	private final TicketsTestbed testbed = new TicketsTestbed();
	private final OpenTool tool = tool();

	@Test
	void opening_OpensATicketForTheAuthor() {
		String result = run(Map.of("topic", "identica", "description", "  The launcher crashes on start.  "));

		TicketEntity ticket = testbed.getRepository().findAll().getFirst();
		assertEquals("Opened the ticket <#42> for the member; tell them to go there.", result);
		assertEquals("identica", ticket.getTopic());
		assertEquals("The launcher crashes on start.", ticket.getDescription());
		assertEquals(Set.of(AUTHOR), ticket.getOpeners());
	}

	@Test
	void theOpener_IsTheMessagesAuthorWhateverTheModelPasses() {
		run(Map.of("topic", "identica", "description", "Help", "member", "7"));

		assertEquals(Set.of(AUTHOR), testbed.getRepository().findAll().getFirst().getOpeners());
		assertEquals(List.of("topic", "description"), tool.parameters().stream().map(parameter -> parameter.getName()).toList());
	}

	@Test
	void theOpenLimit_RefusesTheTicketAsTicketDoes() {
		testbed.getConversations().refuseOpening(ConversationRefusedException.Reason.LIMIT);

		String result = run(Map.of("topic", "identica", "description", "Help"));

		assertEquals("The ticket did not open: tickets.commands.ticket.problem.limit", result);
		assertEquals(List.of(), testbed.getRepository().findAll());
	}

	@Test
	void theCooldown_RefusesTheTicketAsTicketDoes() {
		testbed.getConversations().refuseOpening(ConversationRefusedException.Reason.COOLDOWN);

		String result = run(Map.of("topic", "identica", "description", "Help"));

		assertEquals("The ticket did not open: tickets.commands.ticket.problem.cooldown", result);
	}

	@Test
	void anUnknownTopic_IsAMistakeNamingTheTopics() {
		ToolMistakeException mistake = assertThrows(ToolMistakeException.class,
				() -> run(Map.of("topic", "billing", "description", "Help")));

		assertTrue(mistake.getMessage().startsWith("There is no topic billing; the topics are "), mistake.getMessage());
		assertTrue(mistake.getMessage().contains("identica (tickets.topics.identica.name)"), mistake.getMessage());
		assertEquals(List.of(), testbed.getRepository().findAll());
	}

	@Test
	void withoutATopic_TheOneSuggestedWhereTheMemberWroteIsTaken() {
		run(Map.of("description", "Help"), TicketsTestbed.IDENTICA_HELP);

		assertEquals("identica", testbed.getRepository().findAll().getFirst().getTopic());
	}

	@Test
	void withoutATopicWhereNoneIsSuggested_IsAMistakeNamingTheTopics() {
		ToolMistakeException mistake = assertThrows(ToolMistakeException.class, () -> run(Map.of("description", "Help"), 3L));

		assertTrue(mistake.getMessage().startsWith("No topic is suggested here; name one of "), mistake.getMessage());
		assertEquals(List.of(), testbed.getRepository().findAll());
	}

	@Test
	void anEmptyDescription_IsAMistake() {
		assertThrows(ToolMistakeException.class, () -> run(Map.of("topic", "identica", "description", " ")));
	}

	@Test
	void theTool_IsOfferedOnlyWhileAssistantRuns_AndNotLoadedWithoutIt() {
		PluginScan without = PluginScan.of("me.whereareiam.yui.tickets.command", "tickets", Set.of("assistant"), Set.of());
		PluginScan with = PluginScan.of("me.whereareiam.yui.tickets.command", "tickets", Set.of("assistant"), Set.of("assistant"));

		assertFalse(without.beans().contains(OpenTool.class.getName()));
		assertFalse(without.loaded().contains(OpenTool.class.getName()));
		assertTrue(with.beans().contains(OpenTool.class.getName()));
	}

	private OpenTool tool() {
		TicketPlaces places = new TicketPlaces(testbed.getHome(), testbed.getTopics(), testbed.getSettings());
		TicketAudit audit = new TicketAudit(new RecordingAuditService(), testbed.getTexts(), new PlainEmbeds(), testbed.getNames());
		TicketOpening opening = new TicketOpening(testbed.getTickets(), testbed.getRepository(), places, testbed.getPanel(),
				testbed.getNames(), audit, testbed.getTexts(), testbed.getClock());

		return new OpenTool(opening, testbed.getTopics(), testbed.getSuggestions(), testbed.getNames(), testbed.getFluctlights());
	}

	private String run(Map<String, ?> arguments) {
		return run(arguments, 3L);
	}

	private String run(Map<String, ?> arguments, long channel) {
		MessageChannelUnion written = mock(MessageChannelUnion.class);
		when(written.getIdLong()).thenReturn(channel);
		Message message = mock(Message.class);
		when(message.getChannel()).thenReturn(written);
		User user = mock(User.class);
		when(user.getIdLong()).thenReturn(AUTHOR);
		when(user.getName()).thenReturn("mara");
		Member author = mock(Member.class);
		when(author.getIdLong()).thenReturn(AUTHOR);
		when(author.getUser()).thenReturn(user);
		when(message.getAuthor()).thenReturn(user);

		return tool.run(new ToolCall(new ToolContext("helper", message, author), new MappedToolArguments(arguments)));
	}
}
