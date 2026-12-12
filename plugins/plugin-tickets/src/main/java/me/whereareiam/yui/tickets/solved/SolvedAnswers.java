package me.whereareiam.yui.tickets.solved;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.conversation.Conversation;
import me.whereareiam.yui.api.deadline.Deadline;
import me.whereareiam.yui.api.deadline.DeadlineAction;
import me.whereareiam.yui.api.event.conversation.ConversationClosedEvent;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.tickets.change.TicketClosing;
import me.whereareiam.yui.tickets.entity.TicketEntity;
import me.whereareiam.yui.tickets.message.GeneratedTicketMessages;
import me.whereareiam.yui.tickets.message.TicketMessages;
import me.whereareiam.yui.tickets.repository.TicketRepository;
import me.whereareiam.yui.tickets.ticket.TicketConversations;
import me.whereareiam.yui.tickets.ticket.TicketPanel;
import net.dv8tion.jda.api.JDA;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;

import java.util.Objects;
import java.util.Optional;

/**
 * What the answers to Solved? do, as the prompt's actions: Yes, close closes the ticket in the name of the opener who
 * pressed it, No, still open keeps it open and says so, and nobody answering closes it in Yui's name. A ticket that
 * closes otherwise takes its question with it.
 */
@Configuration(proxyBeanMethods = false)
@RequiredArgsConstructor
public class SolvedAnswers {
	private static final TicketMessages MESSAGES = new GeneratedTicketMessages();

	private final @NotNull TicketRepository repository;
	private final @NotNull TicketConversations tickets;
	private final @NotNull TicketClosing closing;
	private final @NotNull TicketPanel panel;
	private final @NotNull SolvedQuestion question;
	private final @NotNull TextService texts;
	private final @NotNull JDA jda;

	@Bean
	public DeadlineAction solvedYes() {
		return DeadlineAction.of(SolvedQuestion.YES, deadline -> ticket(deadline).ifPresent(ticket -> closing.close(ticket,
				Objects.requireNonNull(deadline.getAnswerer(), "answerer"), texts.resolve(MESSAGES.solved().reason()))));
	}

	@Bean
	public DeadlineAction solvedNo() {
		return DeadlineAction.of(SolvedQuestion.NO, deadline -> ticket(deadline).ifPresent(ticket -> {
			tickets.of(ticket).ifPresent(Conversation::touch);
			panel.note(ticket, MESSAGES.solved().notYet("<@" + deadline.getAnswerer() + ">"));
		}));
	}

	@Bean
	public DeadlineAction solvedUnanswered() {
		return DeadlineAction.of(SolvedQuestion.UNANSWERED, deadline -> ticket(deadline).ifPresent(ticket ->
				closing.close(ticket, jda.getSelfUser().getIdLong(), texts.resolve(MESSAGES.close().unanswered()))));
	}

	@EventListener
	public void onClosed(@NotNull ConversationClosedEvent event) {
		if (TicketConversations.PURPOSE.equals(event.getConversation().getPurpose()))
			question.forget(event.getConversation().getChannel().getIdLong());
	}

	private Optional<TicketEntity> ticket(Deadline deadline) {
		return repository.findByChannelId(Long.parseLong(deadline.getSubject())).filter(TicketEntity::isOpen);
	}
}
