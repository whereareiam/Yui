package me.whereareiam.yui.tickets.change;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.message.embed.Embeds;
import me.whereareiam.yui.api.service.AuditService;
import me.whereareiam.yui.api.type.AuditCategory;
import me.whereareiam.yui.tickets.entity.TicketEntity;
import me.whereareiam.yui.tickets.message.AuditMessages;
import me.whereareiam.yui.tickets.message.GeneratedAuditMessages;
import me.whereareiam.yui.tickets.ticket.TicketTopics;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

/**
 * Posts Tickets' audit entries, {@code tickets.opened}, {@code .closed}, {@code .reopened} and {@code .moved}, in the
 * moderation category, with the texts of {@code messages/<locale>/audit.yml}. A closed ticket's transcript goes with the
 * conversation's own entry, {@code conversation.transcript}.
 */
@Component
@RequiredArgsConstructor
public class TicketAudit {
	private static final AuditMessages MESSAGES = new GeneratedAuditMessages();

	private final @NotNull AuditService audit;
	private final @NotNull TextService texts;
	private final @NotNull Embeds embeds;
	private final @NotNull TicketTopics topics;

	/**
	 * Tickets' audit entries.
	 */
	public enum Entry {
		OPENED, CLOSED, REOPENED, MOVED;

		@NotNull String entry() {
			return "tickets." + name().toLowerCase();
		}

		@NotNull AuditMessages.Entry texts() {
			return switch (this) {
				case OPENED -> MESSAGES.opened();
				case CLOSED -> MESSAGES.closed();
				case REOPENED -> MESSAGES.reopened();
				case MOVED -> MESSAGES.moved();
			};
		}
	}

	/**
	 * @param entry  which entry
	 * @param ticket the ticket
	 * @param member who did it
	 * @param detail what else the entry says, such as the reason it closed
	 */
	public void post(@NotNull Entry entry, @NotNull TicketEntity ticket, long member, @NotNull String detail) {
		long number = ticket.getNumber();
		String topic = topics.name(ticket.getTopic(), null);
		audit.embed(AuditCategory.MODERATION, entry.entry(), locale -> embeds.info()
				.setTitle(texts.resolve(entry.texts().title(number), locale))
				.setDescription(texts.resolve(entry.texts().description("<@" + member + ">", topic, "<#" + ticket.getChannelId() + ">",
						detail), locale))
				.build());
	}
}
