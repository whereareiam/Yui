package me.whereareiam.yui.tickets.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;
import org.jetbrains.annotations.NotNull;

/**
 * {@code messages/<locale>/ticket.yml}: what a ticket's thread shows, its Manage panel, and the question whether it is
 * solved.
 */
@Messages("tickets.ticket")
public interface TicketMessages {
	@NotNull Opened opened();

	@NotNull Panel panel();

	@NotNull Close close();

	@NotNull Solved solved();

	@NotNull Notes notes();

	interface Opened {
		@Default("Ticket #{number} · {topic}")
		@NotNull Message title(long number, @NotNull String topic);

		@Default("Opened by")
		@NotNull Message openers();

		@Default("Claimed by")
		@NotNull Message claimer();

		@Default("nobody yet")
		@NotNull Message unclaimed();

		@Default("Closed")
		@NotNull Message closed();

		@Default("This ticket is no longer kept.")
		@NotNull Message gone();
	}

	interface Panel {
		@Default("Manage #{number}")
		@NotNull Message title(long number);

		@Default("Pick what to do. You see only what you may.")
		@NotNull Message description();

		@Default("This ticket is closed. You may open it again.")
		@NotNull Message closed();

		@Default("Done.")
		@NotNull Message done();

		@Default("You cannot do that in this ticket.")
		@NotNull Message denied();

		@Default("That did not work: {reason}")
		@NotNull Message failed(@NotNull String reason);
	}

	interface Close {
		@Default("Close #{number}")
		@NotNull Message title(long number);

		@Default("Reason")
		@NotNull Message reason();

		@Default("Ticket closed")
		@NotNull Message closed();

		@Default("Closed by {member}: {reason}")
		@NotNull Message description(@NotNull String member, @NotNull String reason);

		@Default("no reason given")
		@NotNull Message noReason();

		@Default("nobody wrote in it for a while")
		@NotNull Message quiet();

		@Default("nobody answered whether it was solved")
		@NotNull Message unanswered();

		@Default("nobody it was for is left in it")
		@NotNull Message empty();

		@Default("Ticket closing")
		@NotNull Message warningTitle();

		@Default("Nobody wrote here for a while, so this ticket closes {time}. Write here or press **Keep open** if you still need help.")
		@NotNull Message warning(@NotNull String time);

		@Default("Opened again by {member}.")
		@NotNull Message reopened(@NotNull String member);
	}

	interface Solved {
		@Default("Is this solved?")
		@NotNull Message title();

		@Default("{helper} thinks so. Press **Yes, close** to close the ticket, or write here if it is not.")
		@NotNull Message description(@NotNull String helper);

		@Default("Yes, close")
		@NotNull Message yes();

		@Default("No, still open")
		@NotNull Message no();

		@Default("solved")
		@NotNull Message reason();

		@Default("{member} says it is not solved yet.")
		@NotNull Message notYet(@NotNull String member);
	}

	interface Notes {
		@Default("{helpers}, {opener} answered.")
		@NotNull Message answered(@NotNull String helpers, @NotNull String opener);

		@Default("{member} claimed this ticket.")
		@NotNull Message claimed(@NotNull String member);

		@Default("{member} let go of this ticket.")
		@NotNull Message unclaimed(@NotNull String member);

		@Default("{member} moved this ticket to {topic}.")
		@NotNull Message moved(@NotNull String member, @NotNull String topic);

		@Default("{member} paused closing this ticket on its own.")
		@NotNull Message paused(@NotNull String member);

		@Default("{member} let this ticket close on its own again.")
		@NotNull Message resumed(@NotNull String member);
	}
}
