package me.whereareiam.yui.tickets.command;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import me.whereareiam.yui.api.action.ActionContext;
import me.whereareiam.yui.api.annotation.Action;
import me.whereareiam.yui.api.exception.ActionRefusedException;
import me.whereareiam.yui.tickets.message.ActionMessages;
import me.whereareiam.yui.tickets.message.GeneratedActionMessages;
import me.whereareiam.yui.tickets.model.Topics;
import me.whereareiam.yui.tickets.open.TicketOpener;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/**
 * The action {@code tickets:open}: a button, such as one of a kept post, opens the dialog of a new ticket, about the
 * topic it names, or with the topic suggested where it was pressed.
 *
 * <pre>{@code
 * buttons:
 *   - action: tickets:open
 *     with:
 *       topic: socialismus
 * }</pre>
 */
@Component
@RequiredArgsConstructor
public class OpenAction {
	private static final ActionMessages.Open MESSAGES = new GeneratedActionMessages().open();

	private final @NotNull TicketOpener opener;
	private final @NotNull ObjectProvider<Topics> topics;

	@Action("open")
	public void open(@NotNull ActionContext context, @NotNull Input input) {
		String topic = input.getTopic();
		if (topic != null && topics.getObject().get(topic).isEmpty()) throw new ActionRefusedException(MESSAGES.unknown(topic));

		opener.open(context.getInteraction(), context.getMember(), topic);
	}

	/**
	 * What a button of {@code tickets:open} carries: the topic, or none to suggest one.
	 */
	@Value
	public static class Input {
		@Nullable String topic;

		@JsonCreator
		public Input(@JsonProperty("topic") @Nullable String topic) {
			this.topic = topic;
		}
	}
}
