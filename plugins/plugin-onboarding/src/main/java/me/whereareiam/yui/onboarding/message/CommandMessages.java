package me.whereareiam.yui.onboarding.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;

/**
 * {@code messages/<locale>/commands.yml}: the texts of {@code /verify}. In a reply, {@code {user}} is the member.
 */
@Messages("onboarding.commands")
public interface CommandMessages {
	Verify verify();

	interface Verify {
		@Default("Starts onboarding for a member by hand")
		Message description();

		@Default("/yui verify @Asuna")
		Message example();

		Variables variables();

		Started started();

		Verified verified();

		Running running();

		Refused refused();
	}

	interface Variables {
		@Default("The member to verify")
		Message user();
	}

	/**
	 * The reply to one outcome of {@code /verify}.
	 */
	interface Reply {
		Message title();

		Message description(String user);
	}

	interface Started extends Reply {
		@Override
		@Default("Onboarding started")
		Message title();

		@Override
		@Default("{user} got a conversation for onboarding.")
		Message description(String user);
	}

	interface Verified extends Reply {
		@Override
		@Default("Verified already")
		Message title();

		@Override
		@Default("{user} is verified and holds the role again.")
		Message description(String user);
	}

	interface Running extends Reply {
		@Override
		@Default("Onboarding already")
		Message title();

		@Override
		@Default("{user} is in the middle of onboarding.")
		Message description(String user);
	}

	interface Refused extends Reply {
		@Override
		@Default("No onboarding")
		Message title();

		@Override
		@Default("No onboarding could start for {user}: a bot, not in the server, or no way to talk to them.")
		Message description(String user);
	}
}
