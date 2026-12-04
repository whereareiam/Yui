package me.whereareiam.yui.common.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;
import org.jetbrains.annotations.NotNull;

/**
 * {@code messages/<locale>/audit.yml}: the audit entries Yui posts about members and updates.
 */
@Messages("audit")
public interface AuditMessages {
	@NotNull Member member();

	@NotNull Update update();

	interface Member {
		@NotNull Join join();

		@NotNull Leave leave();

		@NotNull Kick kick();

		@NotNull Role role();
	}

	interface Join {
		@Default("👋 User Joined")
		@NotNull Message title();

		@Default("{mention} joined the server")
		@NotNull Message description(@NotNull String mention);

		@NotNull Fields fields();

		interface Fields {
			@Default("Target")
			@NotNull Message target();

			@Default("Account Created")
			@NotNull Message accountCreated();
		}
	}

	interface Leave {
		@Default("👋 User Left")
		@NotNull Message title();

		@Default("{mention} left the server")
		@NotNull Message description(@NotNull String mention);

		@NotNull Fields fields();

		interface Fields {
			@Default("Target")
			@NotNull Message target();

			@Default("User")
			@NotNull Message user();

			@Default("Roles")
			@NotNull Message roles();

			@Default("None")
			@NotNull Message none();
		}
	}

	interface Kick {
		@Default("🔨 User Kicked")
		@NotNull Message title();

		@Default("{mention} was kicked from the server")
		@NotNull Message description(@NotNull String mention);

		@NotNull Fields fields();

		interface Fields {
			@Default("Target")
			@NotNull Message target();

			@Default("Reason")
			@NotNull Message reason();

			@Default("Moderator")
			@NotNull Message moderator();
		}
	}

	/**
	 * A role given or taken for a fact, such as {@code onboarding:verified}.
	 */
	interface Role {
		@NotNull Given given();

		@NotNull Taken taken();

		@NotNull Fields fields();

		interface Given {
			@Default("🎭 Role Given")
			@NotNull Message title();

			@Default("{mention} got {roleMention}")
			@NotNull Message description(@NotNull String mention, @NotNull String roleMention);
		}

		interface Taken {
			@Default("🎭 Role Taken")
			@NotNull Message title();

			@Default("{mention} lost {roleMention}")
			@NotNull Message description(@NotNull String mention, @NotNull String roleMention);
		}

		interface Fields {
			@Default("Target")
			@NotNull Message target();

			@Default("Role")
			@NotNull Message role();

			@Default("Reason")
			@NotNull Message reason();
		}
	}

	interface Update {
		@NotNull Available available();

		@NotNull LocalBuild localBuild();
	}

	interface Available {
		@NotNull Release release();

		@NotNull Dev dev();
	}

	interface Release {
		@Default("⬆️ Update available")
		@NotNull Message title(@NotNull String name);

		@Default("A new version of {name} is available!")
		@NotNull Message description(@NotNull String name, @NotNull String current, @NotNull String latest);

		@NotNull Fields fields();

		interface Fields {
			@Default("Current version")
			@NotNull Message current();

			@Default("Latest version")
			@NotNull Message latest();
		}
	}

	interface Dev {
		@Default("⬆️ Updates available")
		@NotNull Message title(@NotNull String name);

		@Default("A newer dev build of {name} is available: {latest}")
		@NotNull Message description(@NotNull String name, @NotNull String latest, int commits);

		@NotNull Fields fields();

		interface Fields {
			@Default("Latest version")
			@NotNull Message latest();

			@Default("Current version")
			@NotNull Message current();
		}
	}

	interface LocalBuild {
		@Default("🛠️ Local development build")
		@NotNull Message title(@NotNull String name);

		@Default("You are running a local dev build of {name}")
		@NotNull Message description(@NotNull String name);
	}
}
