package me.whereareiam.yui.tickets.manage;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import me.whereareiam.yui.api.action.ActionContext;
import me.whereareiam.yui.api.annotation.Action;
import me.whereareiam.yui.api.conversation.Conversation;
import me.whereareiam.yui.tickets.change.TicketChanges;
import me.whereareiam.yui.tickets.entity.TicketEntity;
import me.whereareiam.yui.tickets.ticket.TicketConversations;
import me.whereareiam.yui.tickets.ticket.TicketRights;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/**
 * The member pickers of Manage: {@code tickets:add-opener} and {@code tickets:add-helper} let the picked members in,
 * {@code tickets:remove} takes them out.
 */
@Component
@RequiredArgsConstructor
public class PeopleActions {
	private final @NotNull ManagedTicket managed;
	private final @NotNull TicketChanges changes;

	@Action("add-opener")
	public void addOpener(@NotNull ActionContext context, @NotNull People input) {
		change(context, (ticket, conversation) -> changes.add(ticket, conversation, input.getMembers(), TicketConversations.OPENER));
	}

	@Action("add-helper")
	public void addHelper(@NotNull ActionContext context, @NotNull People input) {
		change(context, (ticket, conversation) -> changes.add(ticket, conversation, input.getMembers(), TicketConversations.HELPER));
	}

	@Action("remove")
	public void remove(@NotNull ActionContext context, @NotNull People input) {
		change(context, (ticket, conversation) -> changes.remove(ticket, conversation, input.getMembers()));
	}

	private void change(ActionContext context, Change change) {
		managed.open(context, TicketRights.Standing::acts).thenAccept(found -> found.ifPresent(ticket ->
				change.apply(ticket.getTicket(), Objects.requireNonNull(ticket.getConversation())).whenComplete((done, failure) -> {
					if (failure != null) managed.failed(context.getInteraction(), failure);
					else managed.done(context.getInteraction());
				})));
	}

	/**
	 * A change of who is in a ticket.
	 */
	@FunctionalInterface
	private interface Change {
		CompletableFuture<Void> apply(TicketEntity ticket, Conversation conversation);
	}

	/**
	 * The members a picker of Manage picked.
	 */
	@Value
	public static class People {
		@NotNull List<Long> members;

		@JsonCreator
		public People(@JsonProperty("members") @Nullable List<Long> members) {
			this.members = members == null ? List.of() : List.copyOf(members);
		}
	}
}
