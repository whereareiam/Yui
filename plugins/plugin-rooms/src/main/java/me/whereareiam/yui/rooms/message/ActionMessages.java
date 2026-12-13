package me.whereareiam.yui.rooms.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;
import org.jetbrains.annotations.NotNull;

/**
 * {@code messages/<locale>/actions.yml}: the labels of the actions Rooms offers, a button's text or a menu's
 * placeholder: {@code rooms:open} for buttons such as one under a panel of {@code panels/}, and the controls of a room's
 * panel.
 */
@Messages("rooms.actions")
public interface ActionMessages {
	@NotNull Open open();

	@NotNull Settings settings();

	@NotNull Invite invite();

	@NotNull Kick kick();

	@NotNull Lock lock();

	@NotNull HandOver handOver();

	@NotNull Preset preset();

	/**
	 * {@code rooms:open}: the member's room, or a new one.
	 */
	interface Open {
		@Default("Create a room")
		@NotNull Message label();
	}

	/**
	 * {@code rooms:settings}: the room's Settings.
	 */
	interface Settings {
		@Default("Settings")
		@NotNull Message label();
	}

	/**
	 * {@code rooms:invite}: lets members in, whatever the room's rule.
	 */
	interface Invite {
		@Default("Invite members")
		@NotNull Message label();
	}

	/**
	 * {@code rooms:kick}: moves members out and keeps them out.
	 */
	interface Kick {
		@Default("Kick and keep out")
		@NotNull Message label();
	}

	/**
	 * {@code rooms:lock}: lets nobody new in but invited members, or everyone again.
	 */
	interface Lock {
		@Default("Lock")
		@NotNull Message label();
	}

	/**
	 * {@code rooms:hand-over}: gives the room to another member.
	 */
	interface HandOver {
		@Default("Hand over to")
		@NotNull Message label();
	}

	/**
	 * {@code rooms:preset}: loads, saves or deletes the owner's presets.
	 */
	interface Preset {
		@Default("Presets")
		@NotNull Message label();
	}
}
