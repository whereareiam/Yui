package me.whereareiam.yui.tickets.manage;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import me.whereareiam.yui.api.action.ActionContext;
import me.whereareiam.yui.api.annotation.Action;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.tickets.change.TicketClosing;
import me.whereareiam.yui.tickets.message.GeneratedTicketMessages;
import me.whereareiam.yui.tickets.message.TicketMessages;
import me.whereareiam.yui.tickets.ticket.TicketRights;
import net.dv8tion.jda.api.components.label.Label;
import net.dv8tion.jda.api.components.textinput.TextInput;
import net.dv8tion.jda.api.components.textinput.TextInputStyle;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * {@code tickets:close}, which asks for a reason in a form and closes the ticket, and {@code tickets:reopen}, which
 * opens a closed ticket's thread again for its openers and those who act in its topic.
 */
@Component
@RequiredArgsConstructor
public class CloseActions {
	private static final TicketMessages.Close MESSAGES = new GeneratedTicketMessages().close();
	private static final String REASON = "reason";
	private static final int LENGTH = 1000;

	private final @NotNull ManagedTicket managed;
	private final @NotNull TicketClosing closing;
	private final @NotNull TextService texts;

	@Action("close")
	public void close(@NotNull ActionContext context, @NotNull Reason input) {
		managed.open(context, TicketRights.Standing::closes).thenAccept(found -> found.ifPresent(ticket -> {
			if (input.getReason() == null && context.canOpenForm()) {
				TextInput reason = TextInput.create(REASON, TextInputStyle.PARAGRAPH).setRequired(false).setMaxLength(LENGTH).build();
				context.openForm(texts.resolve(MESSAGES.title(ticket.getTicket().getNumber()), context.getMember()),
						List.of(Label.of(texts.resolve(MESSAGES.reason(), context.getMember()), reason))).queue();
				return;
			}

			String reason = input.getReason() == null ? "" : input.getReason();
			closing.close(ticket.getTicket(), context.getMember().getId(), reason).whenComplete((closed, failure) -> {
				if (failure != null) managed.failed(context.getInteraction(), failure);
				else managed.done(context.getInteraction());
			});
		}));
	}

	@Action("reopen")
	public void reopen(@NotNull ActionContext context) {
		managed.find(context, TicketRights.Standing::closes).thenAccept(found -> found.ifPresent(ticket -> {
			if (ticket.open() || !(context.getChannel() instanceof ThreadChannel thread)) {
				managed.denied(context.getInteraction());
				return;
			}

			closing.reopen(ticket.getTicket(), thread, context.getMember().getId()).whenComplete((opened, failure) -> {
				if (failure != null) managed.failed(context.getInteraction(), failure);
				else managed.done(context.getInteraction());
			});
		}));
	}

	/**
	 * Why the ticket closes, from the form; none until it was sent.
	 */
	@Value
	public static class Reason {
		@Nullable String reason;

		@JsonCreator
		public Reason(@JsonProperty("reason") @Nullable String reason) {
			this.reason = reason;
		}
	}
}
