package me.whereareiam.yui.common.authority.pending;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;
import org.jetbrains.annotations.NotNull;

/**
 * {@code messages/<locale>/channels.yml}: the names and topics of the channels of {@code channels/}, under
 * {@code categories.<key>} and {@code channels.<key>}, and how Yui asks to confirm the changes that wait.
 */
@Messages("channels")
public interface ChannelsMessages {
	@NotNull Pending pending();

	interface Pending {
		@NotNull Notice notice();

		@Default("Nothing waits for confirmation.")
		@NotNull Message none();

		@Default("Only those authority.yml lets confirm may decide on waiting changes.")
		@NotNull Message denied();

		@NotNull Deletion deletion();

		@NotNull RoleDeletion roleDeletion();

		@NotNull Take take();

		@NotNull Choice choice();

		@NotNull Preview preview();

		@Default("{count, plural, one {# decision applied} other {# decisions applied}}.")
		@NotNull Message applied(int count);
	}

	/**
	 * Posted in the confirmations channel when changes start waiting.
	 */
	interface Notice {
		@Default("⏳ Changes wait for confirmation")
		@NotNull Message title();

		@Default("{count, plural, one {# change waits} other {# changes wait}} for an operator. "
				+ "Review them here or with /yui authority pending.")
		@NotNull Message description(int count);

		@Default("Review")
		@NotNull Message review();
	}

	interface Deletion {
		@Default("Delete {name}?")
		@NotNull Message title(@NotNull String name);

		@Default("It left channels/. Confirming deletes it with everything in it; "
				+ "declining keeps it as it is, and Yui stops keeping it.")
		@NotNull Message description();

		@Default("Delete {name}")
		@NotNull Message line(@NotNull String name);
	}

	interface RoleDeletion {
		@Default("Delete the role {name}?")
		@NotNull Message title(@NotNull String name);

		@Default("It left roles/. Confirming deletes the role, and every member loses it; "
				+ "declining leaves it as it is, and Yui no longer keeps it.")
		@NotNull Message description();

		@Default("Delete the role {name}")
		@NotNull Message line(@NotNull String name);
	}

	interface Take {
		@Default("Take {name} from {count, plural, one {# member} other {# members}}?")
		@NotNull Message title(@NotNull String name, int count);

		@Default("They no longer pass its access, perhaps because a plugin a condition belongs to stopped. "
				+ "Confirming takes their access; declining leaves it, and Yui stops keeping their overwrites.")
		@NotNull Message description();

		@Default("Take {name} from {count, plural, one {# member} other {# members}}")
		@NotNull Message line(@NotNull String name, int count);
	}

	interface Choice {
		@Default("Confirm")
		@NotNull Message confirm();

		@Default("Decline")
		@NotNull Message decline();

		@Default("Decide later")
		@NotNull Message later();
	}

	interface Preview {
		@Default("Your decisions")
		@NotNull Message title();

		@Default("✅ {change}")
		@NotNull Message confirmed(@NotNull String change);

		@Default("✋ {change}")
		@NotNull Message declined(@NotNull String change);

		@Default("No decision yet: every change keeps waiting.")
		@NotNull Message nothing();

		@Default("Apply")
		@NotNull Message apply();
	}
}
