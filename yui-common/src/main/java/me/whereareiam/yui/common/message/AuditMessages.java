package me.whereareiam.yui.common.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;

/**
 * {@code messages/<locale>/audit.yml}: the audit entries Yui posts about members and updates.
 */
@Messages("audit")
public interface AuditMessages {
	Member member();

	Update update();

	interface Member {
		Join join();

		Leave leave();

		Kick kick();

		Role role();
	}

	interface Join {
		@Default("👋 User Joined")
		Message title();

		@Default("{mention} joined the server")
		Message description(String mention);

		Fields fields();

		interface Fields {
			@Default("Target")
			Message target();

			@Default("Account Created")
			Message accountCreated();
		}
	}

	interface Leave {
		@Default("👋 User Left")
		Message title();

		@Default("{mention} left the server")
		Message description(String mention);

		Fields fields();

		interface Fields {
			@Default("Target")
			Message target();
		}
	}

	interface Kick {
		@Default("🔨 User Kicked")
		Message title();

		@Default("{mention} was kicked from the server")
		Message description(String mention);

		Fields fields();

		interface Fields {
			@Default("Target")
			Message target();

			@Default("Reason")
			Message reason();

			@Default("Moderator")
			Message moderator();
		}
	}

	/**
	 * A role given or taken for a fact, such as {@code onboarding:verified}.
	 */
	interface Role {
		@Default("{mention} got {role} ({fact})")
		Message given(String mention, String role, String fact);

		@Default("{mention} lost {role} ({fact})")
		Message taken(String mention, String role, String fact);
	}

	interface Update {
		Available available();

		LocalBuild localBuild();
	}

	interface Available {
		Release release();

		Dev dev();
	}

	interface Release {
		@Default("⬆️ Update available")
		Message title(String name);

		@Default("A new version of {name} is available!")
		Message description(String name, String current, String latest);

		Fields fields();

		interface Fields {
			@Default("Current version")
			Message current();

			@Default("Latest version")
			Message latest();
		}
	}

	interface Dev {
		@Default("⬆️ Updates available")
		Message title(String name);

		@Default("A newer dev build of {name} is available: {latest}")
		Message description(String name, String latest, int commits);

		Fields fields();

		interface Fields {
			@Default("Latest version")
			Message latest();

			@Default("Current version")
			Message current();
		}
	}

	interface LocalBuild {
		@Default("🛠️ Local development build")
		Message title(String name);

		@Default("You are running a local dev build of {name}")
		Message description(String name);
	}
}
