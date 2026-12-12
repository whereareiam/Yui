package me.whereareiam.yui.adapter.command.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;
import me.whereareiam.yui.api.type.AuditCategory;
import org.jetbrains.annotations.NotNull;

/**
 * {@code messages/<locale>/commands.yml}: Yui's own commands, a group per command under its id in
 * {@code commands.yml}. Each has the {@code description}, {@code example} and {@code variables} Discord shows for it,
 * as {@link me.whereareiam.yui.api.command.CommandTexts} finds them, and the texts of its replies.
 */
@Messages("commands")
public interface CommandMessages {
	@NotNull Main main();

	@NotNull HelpMessages help();

	@NotNull Clear clear();

	@NotNull Reload reload();

	@NotNull PluginMessages plugin();

	@NotNull StatusMessages status();

	@NotNull Language language();

	@NotNull UpdateCheckMessages updateCheck();

	@NotNull Audit audit();

	@NotNull AtlasMessages atlas();

	@NotNull Authority authority();

	interface Main {
		@Default("The main command for the bot. In most cases, it is used as a prefix for other commands.")
		@NotNull Message description();

		@Default("/yui")
		@NotNull Message example();
	}

	interface Clear {
		@Default("Clears a user's profile data and reinitializes it. This action cannot be undone.")
		@NotNull Message description();

		@Default("/yui clear @Asuna")
		@NotNull Message example();

		@NotNull Variables variables();

		@NotNull Confirmation confirmation();

		@NotNull Success success();

		@NotNull Cancelled cancelled();

		interface Variables {
			@Default("The member whose profile is cleared")
			@NotNull Message user();
		}

		interface Confirmation {
			@Default("Confirm User Profile Clear")
			@NotNull Message title();

			@Default({
					"You are about to clear the profile data for the following user. This action will:",
					"• Remove all cached profile data",
					"• Delete the user's profile from the database",
					"• Create a fresh, empty profile",
					"",
					"**This action cannot be undone!**"
			})
			@NotNull Message description();

			@Default("**Target User:**")
			@NotNull Message userInfo();
		}

		interface Success {
			@Default("User Profile Cleared")
			@NotNull Message title();

			@Default("The user's profile has been successfully cleared and reinitialized.")
			@NotNull Message description();

			@Default("**Cleared User:**")
			@NotNull Message userInfo();
		}

		interface Cancelled {
			@Default("Operation Cancelled")
			@NotNull Message title();

			@Default("The profile clear operation has been cancelled.")
			@NotNull Message description();
		}
	}

	interface Reload {
		@Default("Reloads all bot components.")
		@NotNull Message description();

		@Default("/yui reload")
		@NotNull Message example();

		@NotNull Confirmation confirmation();

		@NotNull Success success();

		@NotNull Cancelled cancelled();

		@NotNull Error error();

		interface Confirmation {
			@Default("Confirm System Reload")
			@NotNull Message title();

			@Default({
					"You are about to reload the entire system. This action will:",
					"",
					"• Reload all configuration files",
					"• Re-register all Discord commands",
					"• Reload all translation files",
					"• Restart all plugins",
					"• Restart all services",
					"",
					"**This action will temporarily interrupt some bot functionality!**"
			})
			@NotNull Message description();
		}

		interface Success {
			@Default("System Reloaded Successfully")
			@NotNull Message title();

			@Default("All system components have been successfully reloaded with fresh configurations.")
			@NotNull Message description();
		}

		interface Cancelled {
			@Default("Reload Cancelled")
			@NotNull Message title();

			@Default("The system reload operation has been cancelled.")
			@NotNull Message description();
		}

		interface Error {
			@Default("Reload Failed")
			@NotNull Message title();

			@Default("An error occurred during the system reload. Some components may not have been reloaded properly.")
			@NotNull Message description();
		}
	}

	interface Language {
		@Default("Change your language preferences")
		@NotNull Message description();

		@Default("/language")
		@NotNull Message example();

		@NotNull Primary primary();

		@NotNull Additional additional();

		@NotNull Success success();

		@NotNull Cancelled cancelled();

		interface Primary {
			@Default("Select Primary Language")
			@NotNull Message title();

			@Default("Please select your primary language by clicking one of the buttons below.")
			@NotNull Message description();
		}

		interface Additional {
			@Default("Select Additional Languages & Channels")
			@NotNull Message title();

			@Default({
					"Choose any additional languages you understand. These will be used for translations if your primary language "
							+ "is not available.",
					"",
					"For each selected language, a dedicated chat channel will be added, allowing you to connect with others in "
							+ "that language.",
					"Your primary language will also have its own channel automatically."
			})
			@NotNull Message description();
		}

		interface Success {
			@Default("Language Settings Updated")
			@NotNull Message title();
		}

		interface Cancelled {
			@Default("Language Selection Cancelled")
			@NotNull Message title();
		}
	}

	interface Audit {
		@Default("Search the kept audit trail")
		@NotNull Message description();

		@Default("/yui audit member.leave")
		@NotNull Message example();

		@NotNull Variables variables();

		@Default("Audit trail")
		@NotNull Message title();

		@Default("No kept entry matches.")
		@NotNull Message empty();

		@Default("The audit trail is not kept; turn on store in audit.yml.")
		@NotNull Message disabled();

		/**
		 * The head of an entry's line, its category named as {@code audit.yml} names it; the entry's content, as it was
		 * posted, follows on the next line.
		 */
		@Default("**{posted}** · {category, select, MEMBERS {members} MODERATION {moderation} SYSTEM {system} "
				+ "other {{category}}} · `{entry}`")
		@NotNull Message line(@NotNull String posted, @NotNull AuditCategory category, @NotNull String entry);

		interface Variables {
			@Default("Only entries whose name contains this, such as member.leave")
			@NotNull Message entry();
		}
	}

	interface Authority {
		@Default("Review the changes to channels that wait for confirmation")
		@NotNull Message description();

		@Default("/yui authority pending")
		@NotNull Message example();
	}
}
