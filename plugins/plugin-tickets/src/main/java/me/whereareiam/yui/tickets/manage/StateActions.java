package me.whereareiam.yui.tickets.manage;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.action.ActionContext;
import me.whereareiam.yui.api.annotation.Action;
import me.whereareiam.yui.tickets.change.TicketChanges;
import me.whereareiam.yui.tickets.ticket.TicketRights;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.Objects;

/**
 * The actions of Manage that change who holds a ticket and whether it closes on its own: {@code tickets:claim},
 * {@code tickets:unclaim}, {@code tickets:pause}, {@code tickets:resume}, and {@code tickets:join} for those the topic
 * lets read it.
 */
@Component
@RequiredArgsConstructor
public class StateActions {
	private final @NotNull ManagedTicket managed;
	private final @NotNull TicketChanges changes;

	@Action("claim")
	public void claim(@NotNull ActionContext context) {
		managed.open(context, TicketRights.Standing::claims).thenAccept(found -> found.ifPresent(ticket -> {
			changes.claim(ticket.getTicket(), context.getMember().getId());
			managed.done(context.getInteraction());
		}));
	}

	@Action("unclaim")
	public void unclaim(@NotNull ActionContext context) {
		managed.open(context, standing -> standing.getClaimer() != null && standing.acts())
				.thenAccept(found -> found.ifPresent(ticket -> {
					changes.unclaim(ticket.getTicket(), context.getMember().getId());
					managed.done(context.getInteraction());
				}));
	}

	@Action("pause")
	public void pause(@NotNull ActionContext context) {
		managed.open(context, TicketRights.Standing::acts).thenAccept(found -> found.ifPresent(ticket -> {
			changes.pause(ticket.getTicket(), Objects.requireNonNull(ticket.getConversation()), context.getMember().getId());
			managed.done(context.getInteraction());
		}));
	}

	@Action("resume")
	public void resume(@NotNull ActionContext context) {
		managed.open(context, TicketRights.Standing::acts).thenAccept(found -> found.ifPresent(ticket -> {
			changes.resume(ticket.getTicket(), Objects.requireNonNull(ticket.getConversation()), context.getMember().getId());
			managed.done(context.getInteraction());
		}));
	}

	@Action("join")
	public void join(@NotNull ActionContext context) {
		long member = context.getMember().getId();
		managed.open(context, TicketRights.Standing::joins).thenAccept(found -> found.ifPresent(ticket ->
				changes.join(Objects.requireNonNull(ticket.getConversation()), member).whenComplete((done, failure) -> {
					if (failure != null) managed.failed(context.getInteraction(), failure);
					else managed.done(context.getInteraction());
				})));
	}
}
