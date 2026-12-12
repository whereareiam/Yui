package me.whereareiam.yui.tickets.change;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.yui.api.conversation.Conversation;
import me.whereareiam.yui.api.conversation.ConversationPart;
import me.whereareiam.yui.tickets.entity.TicketEntity;
import me.whereareiam.yui.tickets.message.GeneratedTicketMessages;
import me.whereareiam.yui.tickets.message.TicketMessages;
import me.whereareiam.yui.tickets.repository.TicketRepository;
import me.whereareiam.yui.tickets.ticket.TicketConversations;
import me.whereareiam.yui.tickets.ticket.TicketPanel;
import me.whereareiam.yui.tickets.ticket.TicketTopics;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * What the Manage panel changes on an open ticket: who claimed it, whether it closes on its own, who is in it, and its
 * topic. Each change is noted in the thread and shown on its first message.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TicketChanges {
	private static final TicketMessages.Notes NOTES = new GeneratedTicketMessages().notes();

	private final @NotNull TicketRepository repository;
	private final @NotNull TicketConversations tickets;
	private final @NotNull TicketPanel panel;
	private final @NotNull TicketAudit audit;
	private final @NotNull TicketTopics topics;

	public void claim(@NotNull TicketEntity ticket, long member) {
		ticket.setClaimerId(member);
		saved(ticket);
		panel.note(ticket, NOTES.claimed(mention(member)));
	}

	public void unclaim(@NotNull TicketEntity ticket, long member) {
		ticket.setClaimerId(null);
		saved(ticket);
		panel.note(ticket, NOTES.unclaimed(mention(member)));
	}

	public void pause(@NotNull TicketEntity ticket, @NotNull Conversation conversation, long member) {
		conversation.pauseClosing();
		panel.note(ticket, NOTES.paused(mention(member)));
	}

	public void resume(@NotNull TicketEntity ticket, @NotNull Conversation conversation, long member) {
		conversation.resumeClosing();
		panel.note(ticket, NOTES.resumed(mention(member)));
	}

	/**
	 * Lets people into the ticket: openers are who it is for, held to the limit of open tickets; helpers help.
	 *
	 * @return completes once they are in, or failed for the first who could not be added
	 */
	public @NotNull CompletableFuture<Void> add(@NotNull TicketEntity ticket, @NotNull Conversation conversation,
												@NotNull List<Long> people, @NotNull ConversationPart part) {
		CompletableFuture<Void> added = CompletableFuture.completedFuture(null);
		for (long person : people)
			added = added.thenCompose(ignored -> conversation.add(person, part)).thenRun(() -> {
				if (part.equals(TicketConversations.OPENER)) ticket.getOpeners().add(person);
				else ticket.getOpeners().remove(person);
			});

		return added.whenComplete((done, failure) -> saved(ticket));
	}

	/**
	 * Takes people out of the ticket. A helper the topic's access lets in is added again by it; once no opener is left,
	 * the ticket closes.
	 */
	public @NotNull CompletableFuture<Void> remove(@NotNull TicketEntity ticket, @NotNull Conversation conversation,
												   @NotNull List<Long> people) {
		people.forEach(ticket.getOpeners()::remove);
		saved(ticket);

		return CompletableFuture.allOf(people.stream().map(conversation::remove).toArray(CompletableFuture[]::new));
	}

	/**
	 * A member the topic lets read the ticket joins it as a helper.
	 */
	public @NotNull CompletableFuture<Void> join(@NotNull Conversation conversation, long member) {
		return conversation.add(member, TicketConversations.HELPER);
	}

	/**
	 * Moves the ticket to another topic: its helpers become the new topic's, its thread keeps its place.
	 */
	public void move(@NotNull TicketEntity ticket, @NotNull String topic, long member) {
		String from = topics.name(ticket.getTopic(), null);
		ticket.setTopic(topic);
		ticket.setClaimerId(null);
		saved(ticket);
		tickets.keepAccess(ticket);

		panel.note(ticket, NOTES.moved(mention(member), topics.name(topic, null)));
		audit.post(TicketAudit.Entry.MOVED, ticket, member, from);
		log.info("[Tickets] {} moved ticket #{} in {} to {}", member, ticket.getId(), ticket.getChannelId(), topic);
	}

	private void saved(TicketEntity ticket) {
		repository.save(ticket);
		panel.redraw(ticket);
	}

	private static String mention(long member) {
		return "<@" + member + ">";
	}
}
