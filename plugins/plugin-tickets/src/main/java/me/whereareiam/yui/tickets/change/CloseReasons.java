package me.whereareiam.yui.tickets.change;

import lombok.RequiredArgsConstructor;
import lombok.Value;
import me.whereareiam.yui.api.conversation.Conversation;
import me.whereareiam.yui.api.conversation.ConversationPart;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.tickets.message.GeneratedTicketMessages;
import me.whereareiam.yui.tickets.message.TicketMessages;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

/**
 * Who closed a ticket that closed on its own, and why: Yui, because nobody wrote, or because no opener was left.
 */
@Component
@RequiredArgsConstructor
public class CloseReasons {
	private static final TicketMessages.Close MESSAGES = new GeneratedTicketMessages().close();

	private final @NotNull TextService texts;

	/**
	 * @param conversation the ticket's conversation, as it closed
	 * @return who closed it and why
	 */
	@NotNull Closer of(@NotNull Conversation conversation) {
		long self = conversation.getChannel().getJDA().getSelfUser().getIdLong();
		boolean empty = conversation.getPeople().values().stream().noneMatch(ConversationPart::isCounted);

		return new Closer(self, texts.resolve(empty ? MESSAGES.empty() : MESSAGES.quiet()));
	}

	/**
	 * Who closed a ticket, and why.
	 */
	@Value
	static class Closer {
		long member;
		@NotNull String reason;
	}
}
