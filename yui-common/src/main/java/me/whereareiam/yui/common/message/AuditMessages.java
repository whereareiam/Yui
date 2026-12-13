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

	@NotNull Authority authority();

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
		@Default("🎭 Roles Changed")
		@NotNull Message title();

		@Default("The roles of {mention} changed")
		@NotNull Message description(@NotNull String mention);

		@NotNull Fields fields();

		interface Fields {
			@Default("Target")
			@NotNull Message target();

			@Default("Given")
			@NotNull Message given();

			@Default("Taken")
			@NotNull Message taken();
		}
	}

	interface Update {
		@NotNull Available available();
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
		@NotNull Message description(@NotNull String name, @NotNull String latest);

		@NotNull Fields fields();

		interface Fields {
			@Default("Latest version")
			@NotNull Message latest();

			@Default("Current version")
			@NotNull Message current();
		}
	}


	/**
	 * What Yui did to the channels of {@code channels/} and the roles of {@code roles/}, and what an operator decided.
	 */
	interface Authority {
		@NotNull ChannelCreated channelCreated();

		@NotNull ChannelTaken channelTaken();

		@NotNull ChannelDeleted channelDeleted();

		@NotNull RoleCreated roleCreated();

		@NotNull RoleTaken roleTaken();

		@NotNull RoleDeleted roleDeleted();

		@NotNull Declined declined();
	}

	interface ChannelCreated {
		@Default("🏗️ Channel Made")
		@NotNull Message title();

		@Default("{channel} was made for {key} of channels/")
		@NotNull Message description(@NotNull String channel, @NotNull String key);
	}

	interface ChannelTaken {
		@Default("🤝 Channel Taken Over")
		@NotNull Message title();

		@Default("{channel} is kept for {key} of channels/ now; its role overwrites gave way to its access")
		@NotNull Message description(@NotNull String channel, @NotNull String key);
	}

	interface ChannelDeleted {
		@Default("🗑️ Channel Deleted")
		@NotNull Message title();

		@Default("{name} left channels/ and was deleted, as {confirmer} confirmed")
		@NotNull Message description(@NotNull String name, @NotNull String confirmer);
	}

	interface RoleCreated {
		@Default("🏗️ Role Made")
		@NotNull Message title();

		@Default("{mention} was made for {key} of roles/")
		@NotNull Message description(@NotNull String mention, @NotNull String key);
	}

	interface RoleTaken {
		@Default("🤝 Role Taken Over")
		@NotNull Message title();

		@Default("{mention} is kept for {key} of roles/ now")
		@NotNull Message description(@NotNull String mention, @NotNull String key);
	}

	interface RoleDeleted {
		@Default("🗑️ Role Deleted")
		@NotNull Message title();

		@Default("{name} left roles/ and was deleted, as {confirmer} confirmed")
		@NotNull Message description(@NotNull String name, @NotNull String confirmer);
	}

	interface Declined {
		@Default("⚖️ Change Declined")
		@NotNull Message title();

		@Default("{confirmer} declined: {change}. Yui left it as it is and stopped keeping it.")
		@NotNull Message description(@NotNull String confirmer, @NotNull String change);
	}
}
