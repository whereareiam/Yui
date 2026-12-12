package me.whereareiam.yui.tickets.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;
import org.jetbrains.annotations.NotNull;

/**
 * {@code messages/<locale>/actions.yml}: the labels of the buttons and menus that set off Tickets' actions.
 */
@Messages("tickets.actions")
public interface ActionMessages {
	@NotNull Open open();

	@NotNull Label manage();

	@NotNull Claim claim();

	@NotNull Unclaim unclaim();

	@NotNull Pause pause();

	@NotNull Resume resume();

	@NotNull AddOpener addOpener();

	@NotNull AddHelper addHelper();

	@NotNull Remove remove();

	@NotNull Move move();

	@NotNull Join join();

	@NotNull Close close();

	@NotNull Reopen reopen();

	/**
	 * An action's label, what its button or menu shows.
	 */
	interface Label {
		@Default("Manage")
		@NotNull Message label();
	}

	interface Open {
		@Default("Open a ticket")
		@NotNull Message label();

		@Default("There is no topic {topic}.")
		@NotNull Message unknown(@NotNull String topic);
	}

	interface Claim extends Label {
		@Override
		@Default("Claim")
		@NotNull Message label();
	}

	interface Unclaim extends Label {
		@Override
		@Default("Unclaim")
		@NotNull Message label();
	}

	interface Pause extends Label {
		@Override
		@Default("Pause auto-close")
		@NotNull Message label();
	}

	interface Resume extends Label {
		@Override
		@Default("Resume auto-close")
		@NotNull Message label();
	}

	interface AddOpener extends Label {
		@Override
		@Default("Add openers")
		@NotNull Message label();
	}

	interface AddHelper extends Label {
		@Override
		@Default("Add helpers")
		@NotNull Message label();
	}

	interface Remove extends Label {
		@Override
		@Default("Remove people")
		@NotNull Message label();
	}

	interface Move extends Label {
		@Override
		@Default("Move to another topic")
		@NotNull Message label();
	}

	interface Join extends Label {
		@Override
		@Default("Join")
		@NotNull Message label();
	}

	interface Close extends Label {
		@Override
		@Default("Close")
		@NotNull Message label();
	}

	interface Reopen extends Label {
		@Override
		@Default("Reopen")
		@NotNull Message label();
	}
}
