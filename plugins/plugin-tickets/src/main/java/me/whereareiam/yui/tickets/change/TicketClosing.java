package me.whereareiam.yui.tickets.change;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.conversation.Conversation;
import me.whereareiam.yui.api.conversation.ConversationService;
import me.whereareiam.yui.api.event.conversation.ConversationClosedEvent;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.tickets.entity.TicketClosure;
import me.whereareiam.yui.tickets.entity.TicketEntity;
import me.whereareiam.yui.tickets.message.GeneratedTicketMessages;
import me.whereareiam.yui.tickets.message.TicketMessages;
import me.whereareiam.yui.tickets.repository.TicketRepository;
import me.whereareiam.yui.tickets.ticket.TicketConversations;
import me.whereareiam.yui.tickets.ticket.TicketPanel;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.concurrent.CompletableFuture;

/**
 * Closes tickets and opens them again. A ticket closed by hand and one that closes on its own, after quiet or once no
 * opener is left, end the same way: its panel shows why, a closing note goes in before the thread is archived, the
 * audit entry and the transcript are written, and its helpers are no longer kept in step. Manage under a closed ticket
 * offers Reopen.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TicketClosing {
	private static final TicketMessages.Close MESSAGES = new GeneratedTicketMessages().close();

	private final @NotNull ConversationService conversations;
	private final @NotNull TicketConversations tickets;
	private final @NotNull TicketRepository repository;
	private final @NotNull CloseReasons reasons;
	private final @NotNull TicketPanel panel;
	private final @NotNull TicketAudit audit;
	private final @NotNull TextService texts;
	private final @NotNull Clock clock;

	/**
	 * Closes a ticket by hand.
	 *
	 * @param ticket the ticket
	 * @param member who closes it
	 * @param reason why, or blank for none
	 * @return completes once it is closed
	 */
	public @NotNull CompletableFuture<Void> close(@NotNull TicketEntity ticket, long member, @NotNull String reason) {
		Conversation conversation = tickets.of(ticket).orElse(null);
		if (conversation == null || !ticket.isOpen()) return CompletableFuture.completedFuture(null);

		String why = reason.isBlank() ? texts.resolve(MESSAGES.noReason()) : reason;
		closed(ticket, member, why);

		return panel.closing(ticket, member, why).thenCompose(posted -> conversations.close(conversation));
	}

	/**
	 * Opens a closed ticket's thread again, held to the limits like a new ticket.
	 *
	 * @param ticket the ticket
	 * @param thread its thread
	 * @param member who opens it
	 * @return completes once it is open
	 */
	public @NotNull CompletableFuture<Void> reopen(@NotNull TicketEntity ticket, @NotNull ThreadChannel thread, long member) {
		return conversations.reopen(TicketConversations.PURPOSE, thread, tickets.openers(ticket), tickets.options(null, null))
				.thenAccept(conversation -> {
					ticket.setClosure(TicketClosure.open());
					repository.save(ticket);
					tickets.keepAccess(ticket);
					panel.redraw(ticket);

					thread.sendMessage(texts.resolve(MESSAGES.reopened("<@" + member + ">"))).queue();
					audit.post(TicketAudit.Entry.REOPENED, ticket, member, "");
					log.info("[Tickets] {} opened ticket #{} again", member, ticket.getId());
				});
	}

	@EventListener
	public void onClosed(@NotNull ConversationClosedEvent event) {
		Conversation conversation = event.getConversation();
		if (!TicketConversations.PURPOSE.equals(conversation.getPurpose())) return;

		TicketEntity ticket = repository.findByChannelId(conversation.getChannel().getIdLong()).orElse(null);
		if (ticket == null) return;

		tickets.release(ticket);
		if (!ticket.isOpen()) return;

		// Closed on its own: the closing note goes in before the thread is archived.
		CloseReasons.Closer closer = reasons.of(conversation);
		closed(ticket, closer.getMember(), closer.getReason());
		panel.closing(ticket, closer.getMember(), closer.getReason()).join();
	}

	private void closed(TicketEntity ticket, long member, String reason) {
		ticket.setClosure(new TicketClosure(clock.instant(), reason));
		repository.save(ticket);
		panel.redraw(ticket);
		audit.post(TicketAudit.Entry.CLOSED, ticket, member, reason);
		log.info("[Tickets] Ticket #{} closed: {}", ticket.getId(), reason);
	}
}
