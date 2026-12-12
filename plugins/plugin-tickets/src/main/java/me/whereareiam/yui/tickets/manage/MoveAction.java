package me.whereareiam.yui.tickets.manage;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import me.whereareiam.yui.api.action.ActionContext;
import me.whereareiam.yui.api.annotation.Action;
import me.whereareiam.yui.tickets.change.TicketChanges;
import me.whereareiam.yui.tickets.model.Topics;
import me.whereareiam.yui.tickets.ticket.TicketRights;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/**
 * The topic menu of Manage, {@code tickets:move}: the ticket takes the chosen topic and its helpers.
 */
@Component
@RequiredArgsConstructor
public class MoveAction {
	private final @NotNull ManagedTicket managed;
	private final @NotNull TicketChanges changes;
	private final @NotNull ObjectProvider<Topics> topics;

	@Action("move")
	public void move(@NotNull ActionContext context, @NotNull Topic input) {
		managed.open(context, TicketRights.Standing::acts).thenAccept(found -> found.ifPresent(ticket -> {
			if (topics.getObject().get(input.getTopic()).isEmpty() || input.getTopic().equals(ticket.getTicket().getTopic())) {
				managed.denied(context.getInteraction());
				return;
			}

			changes.move(ticket.getTicket(), input.getTopic(), context.getMember().getId());
			managed.done(context.getInteraction());
		}));
	}

	/**
	 * The topic the menu chose.
	 */
	@Value
	public static class Topic {
		@NotNull String topic;

		@JsonCreator
		public Topic(@JsonProperty("topic") @NotNull String topic) {
			this.topic = topic;
		}
	}
}
