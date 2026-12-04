package me.whereareiam.yui.adapter.command.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;

/**
 * {@code messages/<locale>/commands.yml}: Yui's own commands, a group per command under its id in
 * {@code commands.yml}. Each has the {@code description}, {@code example} and {@code variables} Discord shows for it,
 * as {@link me.whereareiam.yui.api.command.CommandTexts} finds them, and the texts of its replies.
 */
@Messages("commands")
public interface CommandMessages {
	Main main();

	HelpMessages help();

	Clear clear();

	Reload reload();

	PluginMessages plugin();

	StatusMessages status();

	Language language();

	UpdateCheckMessages updateCheck();

	Audit audit();

	interface Main {
		@Default("The main command for the bot. In most cases, it is used as a prefix for other commands.")
		Message description();

		@Default("/yui")
		Message example();
	}

	interface Clear {
		@Default("Clears a user's profile data and reinitializes it. This action cannot be undone.")
		Message description();

		@Default("/yui clear @Asuna")
		Message example();

		Variables variables();

		Confirmation confirmation();

		Success success();

		Cancelled cancelled();

		interface Variables {
			@Default("The member whose profile is cleared")
			Message user();
		}

		interface Confirmation {
			@Default("Confirm User Profile Clear")
			Message title();

			@Default({
					"You are about to clear the profile data for the following user. This action will:",
					"• Remove all cached profile data",
					"• Delete the user's profile from the database",
					"• Create a fresh, empty profile",
					"",
					"**This action cannot be undone!**"
			})
			Message description();

			@Default("**Target User:**")
			Message userInfo();
		}

		interface Success {
			@Default("User Profile Cleared")
			Message title();

			@Default("The user's profile has been successfully cleared and reinitialized.")
			Message description();

			@Default("**Cleared User:**")
			Message userInfo();
		}

		interface Cancelled {
			@Default("Operation Cancelled")
			Message title();

			@Default("The profile clear operation has been cancelled.")
			Message description();
		}
	}

	interface Reload {
		@Default("Reloads all bot components.")
		Message description();

		@Default("/yui reload")
		Message example();

		Confirmation confirmation();

		Success success();

		Cancelled cancelled();

		Error error();

		interface Confirmation {
			@Default("Confirm System Reload")
			Message title();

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
			Message description();
		}

		interface Success {
			@Default("System Reloaded Successfully")
			Message title();

			@Default("All system components have been successfully reloaded with fresh configurations.")
			Message description();
		}

		interface Cancelled {
			@Default("Reload Cancelled")
			Message title();

			@Default("The system reload operation has been cancelled.")
			Message description();
		}

		interface Error {
			@Default("Reload Failed")
			Message title();

			@Default("An error occurred during the system reload. Some components may not have been reloaded properly.")
			Message description();
		}
	}

	interface Language {
		@Default("Change your language preferences")
		Message description();

		@Default("/language")
		Message example();

		Primary primary();

		Additional additional();

		Success success();

		Cancelled cancelled();

		interface Primary {
			@Default("Select Primary Language")
			Message title();

			@Default("Please select your primary language by clicking one of the buttons below.")
			Message description();
		}

		interface Additional {
			@Default("Select Additional Languages & Channels")
			Message title();

			@Default({
					"Choose any additional languages you understand. These will be used for translations if your primary language is not available.",
					"",
					"For each selected language, a dedicated chat channel will be added, allowing you to connect with others in that language.",
					"Your primary language will also have its own channel automatically."
			})
			Message description();
		}

		interface Success {
			@Default("Language Settings Updated")
			Message title();
		}

		interface Cancelled {
			@Default("Language Selection Cancelled")
			Message title();
		}
	}

	interface Audit {
		@Default("Search the kept audit trail")
		Message description();

		@Default("/yui audit member.leave")
		Message example();

		Variables variables();

		@Default("Audit trail")
		Message title();

		@Default("No kept entry matches.")
		Message empty();

		@Default("The audit trail is not kept; turn on store in audit.yml.")
		Message disabled();

		/**
		 * The head of an entry's line; the entry's content, as it was posted, follows on the next line.
		 */
		@Default("**{posted}** · {category} · `{entry}`")
		Message line(String posted, String category, String entry);

		interface Variables {
			@Default("Only entries whose name contains this, such as member.leave")
			Message entry();
		}
	}
}
