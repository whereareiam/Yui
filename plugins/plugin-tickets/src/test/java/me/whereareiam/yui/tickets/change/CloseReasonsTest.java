package me.whereareiam.yui.tickets.change;

import me.whereareiam.yui.api.conversation.Conversation;
import me.whereareiam.yui.api.conversation.InMemoryConversationService;
import me.whereareiam.yui.api.conversation.config.ConversationOptions;
import me.whereareiam.yui.api.message.KeyTextService;
import me.whereareiam.yui.tickets.ticket.TicketConversations;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.SelfUser;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Who closed a ticket that closed on its own, and why: Yui, because nobody wrote or no opener was left.
 */
class CloseReasonsTest {
	private static final long THREAD = 42L;
	private static final long SELF = 100L;
	private static final long MARA = 1L;
	private static final long INNA = 2L;

	private final CloseReasons reasons = new CloseReasons(new KeyTextService());
	private Conversation ticket;

	@BeforeEach
	void setUp() {
		MessageChannel channel = mock(MessageChannel.class);
		JDA jda = mock(JDA.class);
		SelfUser self = mock(SelfUser.class);
		when(self.getIdLong()).thenReturn(SELF);
		when(jda.getSelfUser()).thenReturn(self);
		when(channel.getJDA()).thenReturn(jda);
		when(channel.getIdLong()).thenReturn(THREAD);
		ticket = new InMemoryConversationService(channel).open(TicketConversations.PURPOSE,
				Map.of(MARA, TicketConversations.OPENER, INNA, TicketConversations.HELPER), ConversationOptions.none()).join();
	}

	@Test
	void onItsOwn_IsQuiet() {
		CloseReasons.Closer quiet = reasons.of(ticket);

		assertEquals(SELF, quiet.getMember());
		assertEquals("tickets.ticket.close.quiet", quiet.getReason());
	}

	@Test
	void withNoOpenerLeft_IsThatNobodyIsLeft() {
		ticket.remove(MARA).join();

		assertEquals("tickets.ticket.close.empty", reasons.of(ticket).getReason());
	}
}
