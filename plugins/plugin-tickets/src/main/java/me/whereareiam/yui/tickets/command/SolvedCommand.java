package me.whereareiam.yui.tickets.command;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.annotation.command.Command;
import me.whereareiam.yui.api.annotation.command.Definition;
import me.whereareiam.yui.api.command.Interaction;
import me.whereareiam.yui.api.conversation.Conversation;
import me.whereareiam.yui.api.message.Replies;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.tickets.entity.TicketEntity;
import me.whereareiam.yui.tickets.message.CommandMessages;
import me.whereareiam.yui.tickets.message.GeneratedCommandMessages;
import me.whereareiam.yui.tickets.repository.TicketRepository;
import me.whereareiam.yui.tickets.solved.SolvedQuestion;
import me.whereareiam.yui.tickets.ticket.TicketConversations;
import me.whereareiam.yui.tickets.ticket.TicketRights;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * {@code /solved}: a helper asks a ticket's openers whether it is solved.
 */
@Component
@RequiredArgsConstructor
public class SolvedCommand {
	private static final CommandMessages.Solved MESSAGES = new GeneratedCommandMessages().solved();

	private final @NotNull TicketRepository repository;
	private final @NotNull TicketConversations tickets;
	private final @NotNull TicketRights rights;
	private final @NotNull SolvedQuestion question;
	private final @NotNull Replies replies;

	@Definition("solved")
	@Command("solved")
	public void onCommand(@NotNull Interaction interaction) {
		IReplyCallback reply = Objects.requireNonNull(interaction.getReplyCallback(), "replyCallback");
		Fluctlight member = interaction.getFluctlight();
		TicketEntity ticket = repository.findByChannelId(reply.getChannelIdLong()).filter(TicketEntity::isOpen).orElse(null);
		Conversation conversation = ticket == null ? null : tickets.of(ticket).orElse(null);
		if (ticket == null || conversation == null) {
			replies.warning(reply, MESSAGES.notTicket());
			return;
		}
		rights.of(ticket, member.getId()).thenAccept(standing -> {
			if (!standing.helps() && !standing.acts()) {
				replies.warning(reply, MESSAGES.denied());
				return;
			}

			question.ask(ticket, member.getId());
			replies.success(reply, MESSAGES.asked());
		});
	}
}
