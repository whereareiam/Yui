package me.whereareiam.yui.tickets.manage;

import lombok.RequiredArgsConstructor;
import lombok.Value;
import me.whereareiam.yui.api.action.ActionContext;
import me.whereareiam.yui.api.conversation.Conversation;
import me.whereareiam.yui.api.message.Replies;
import me.whereareiam.yui.tickets.entity.TicketEntity;
import me.whereareiam.yui.tickets.message.GeneratedTicketMessages;
import me.whereareiam.yui.tickets.message.TicketMessages;
import me.whereareiam.yui.tickets.repository.TicketRepository;
import me.whereareiam.yui.tickets.ticket.TicketConversations;
import me.whereareiam.yui.tickets.ticket.TicketRights;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;

/**
 * Finds the ticket an action was set off in, with where the member stands in it, and answers them, in a reply only they
 * see, as every answer of Manage is: done, failed, or that they may not. A closed ticket's thread is not kept, so it is
 * kept again for as long as it takes to find where the member stands.
 */
@Component
@RequiredArgsConstructor
public class ManagedTicket {
	private static final TicketMessages.Panel MESSAGES = new GeneratedTicketMessages().panel();

	private final @NotNull TicketRepository repository;
	private final @NotNull TicketConversations tickets;
	private final @NotNull TicketRights rights;
	private final @NotNull Replies replies;

	/**
	 * @param context where the action was set off
	 * @param may     whether the member may do it, from where they stand
	 * @return the ticket, its conversation while it is open, and where the member stands; empty, the member answered, when
	 * there is no ticket there or they may not
	 */
	@NotNull CompletableFuture<Optional<Found>> find(@NotNull ActionContext context, @NotNull Predicate<TicketRights.Standing> may) {
		TicketEntity ticket = repository.findByChannelId(context.getChannel().getIdLong()).orElse(null);
		if (ticket == null) {
			denied(context.getInteraction());
			return CompletableFuture.completedFuture(Optional.empty());
		}

		if (!ticket.isOpen()) tickets.keepAccess(ticket);
		Conversation conversation = ticket.isOpen() ? tickets.of(ticket).orElse(null) : null;

		return rights.of(ticket, context.getMember().getId()).thenApply(standing -> {
			if (!ticket.isOpen()) tickets.release(ticket);
			if (!may.test(standing)) {
				denied(context.getInteraction());
				return Optional.empty();
			}

			return Optional.of(new Found(ticket, conversation, standing));
		});
	}

	/**
	 * Finds the open ticket an action was set off in, as {@link #find} does; a closed ticket is answered as one the member
	 * may not change.
	 */
	@NotNull CompletableFuture<Optional<Found>> open(@NotNull ActionContext context, @NotNull Predicate<TicketRights.Standing> may) {
		return find(context, may).thenApply(found -> {
			if (found.isEmpty() || found.get().open()) return found;

			denied(context.getInteraction());
			return Optional.empty();
		});
	}

	/**
	 * Answers that what the member asked was done.
	 */
	void done(@NotNull IReplyCallback interaction) {
		replies.success(interaction, MESSAGES.done());
	}

	/**
	 * Answers that what the member asked failed, and why.
	 */
	void failed(@NotNull IReplyCallback interaction, @NotNull Throwable failure) {
		Throwable cause = failure.getCause() != null ? failure.getCause() : failure;
		replies.error(interaction, MESSAGES.failed(String.valueOf(cause.getMessage())));
	}

	/**
	 * Answers that the member may not do what they asked.
	 */
	void denied(@NotNull IReplyCallback interaction) {
		replies.warning(interaction, MESSAGES.denied());
	}

	/**
	 * A ticket, its conversation while it is open, and where the member stands in it.
	 */
	@Value
	static class Found {
		@NotNull TicketEntity ticket;
		@Nullable Conversation conversation;
		TicketRights.@NotNull Standing standing;

		/**
		 * @return whether the ticket is open, with its conversation
		 */
		boolean open() {
			return conversation != null;
		}
	}
}
