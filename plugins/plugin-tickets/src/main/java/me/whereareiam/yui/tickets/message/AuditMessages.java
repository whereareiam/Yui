package me.whereareiam.yui.tickets.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;
import org.jetbrains.annotations.NotNull;

/**
 * {@code messages/<locale>/audit.yml}: Tickets' audit entries, {@code tickets.opened} and the others. {@code {number}}
 * is the ticket's number, {@code {member}} who did it, {@code {topic}} the ticket's topic, {@code {thread}} its thread,
 * and {@code {detail}} what else the entry says, such as the reason it closed.
 */
@Messages("tickets.audit")
public interface AuditMessages {
	@NotNull Opened opened();

	@NotNull Closed closed();

	@NotNull Reopened reopened();

	@NotNull Moved moved();

	/**
	 * The texts of one entry.
	 */
	interface Entry {
		@NotNull Message title(long number);

		@NotNull Message description(@NotNull String member, @NotNull String topic, @NotNull String thread, @NotNull String detail);
	}

	interface Opened extends Entry {
		@Override
		@Default("Ticket #{number} opened")
		@NotNull Message title(long number);

		@Override
		@Default("{member} opened a ticket about {topic}: {thread}\n{detail}")
		@NotNull Message description(@NotNull String member, @NotNull String topic, @NotNull String thread, @NotNull String detail);
	}

	interface Closed extends Entry {
		@Override
		@Default("Ticket #{number} closed")
		@NotNull Message title(long number);

		@Override
		@Default("{member} closed {thread} ({topic}): {detail}")
		@NotNull Message description(@NotNull String member, @NotNull String topic, @NotNull String thread, @NotNull String detail);
	}

	interface Reopened extends Entry {
		@Override
		@Default("Ticket #{number} reopened")
		@NotNull Message title(long number);

		@Override
		@Default("{member} opened {thread} ({topic}) again. {detail}")
		@NotNull Message description(@NotNull String member, @NotNull String topic, @NotNull String thread, @NotNull String detail);
	}

	interface Moved extends Entry {
		@Override
		@Default("Ticket #{number} moved")
		@NotNull Message title(long number);

		@Override
		@Default("{member} moved {thread} from {detail} to {topic}.")
		@NotNull Message description(@NotNull String member, @NotNull String topic, @NotNull String thread, @NotNull String detail);
	}
}
