package me.whereareiam.yui.tickets.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;
import org.jetbrains.annotations.NotNull;

/**
 * {@code messages/<locale>/commands.yml}: the texts of {@code /ticket}, its dialog, and {@code /solved}.
 */
@Messages("tickets.commands")
public interface CommandMessages {
	@NotNull Ticket ticket();

	@NotNull Solved solved();

	interface Ticket {
		@Default("Open a private ticket with the team of a topic")
		@NotNull Message description();

		@Default("/ticket")
		@NotNull Message example();

		@NotNull Topic topic();

		@NotNull People people();

		@NotNull Describe describe();

		@NotNull Confirm confirm();

		@NotNull Problem problem();
	}

	interface Topic {
		@Default("Topic")
		@NotNull Message title();

		@Default("What is your ticket about? Pick its topic from the menu.")
		@NotNull Message description();

		@Default("What is your ticket about? **{topic}** is suggested here; pick another from the menu if it is not right.")
		@NotNull Message suggested(@NotNull String topic);
	}

	interface People {
		@Default("Anyone else?")
		@NotNull Message title();

		@Default("Does someone else have this problem and should be in the ticket with you?")
		@NotNull Message description();

		@Default("Who else? Pick them in the menu.")
		@NotNull Message whom();

		@Default("Yes, someone else")
		@NotNull Message yes();

		@Default("No, just me")
		@NotNull Message no();
	}

	interface Describe {
		@Default("Description")
		@NotNull Message title();

		@Default("Describe what you need with **Fill in**: what happened, what you expected, and what you tried.")
		@NotNull Message description();

		@Default("What do you need help with?")
		@NotNull Message field();
	}

	interface Confirm {
		@Default("Open ticket")
		@NotNull Message label();

		@Default("Your ticket is open: {thread}")
		@NotNull Message opened(@NotNull String thread);

		@Default("With")
		@NotNull Message with();
	}

	interface Problem {
		@Default("There are no topics to open a ticket about yet.")
		@NotNull Message noTopics();

		@Default("Tickets cannot be opened here; use /ticket in a text channel.")
		@NotNull Message noPlace();

		@Default("You have as many tickets open as you may.")
		@NotNull Message limit();

		@Default("You closed a ticket a moment ago; wait a little before opening the next.")
		@NotNull Message cooldown();

		@Default("The ticket could not be opened.")
		@NotNull Message failed();
	}

	interface Solved {
		@Default("Ask the openers of this ticket whether it is solved")
		@NotNull Message description();

		@Default("/solved")
		@NotNull Message example();

		@Default("This is not an open ticket.")
		@NotNull Message notTicket();

		@Default("Only the ticket's helpers may ask that.")
		@NotNull Message denied();

		@Default("Asked.")
		@NotNull Message asked();
	}
}
