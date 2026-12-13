package me.whereareiam.yui.onboarding.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;

/**
 * {@code messages/<locale>/settings.yml}: the texts of {@code settings.yml}'s choices, such as the reason of a kick
 * after the deadline and the welcome of a newly verified member, where {@code {member}} is their mention.
 */
@Messages("onboarding.settings")
public interface SettingsMessages {
	Deadline deadline();

	Welcome welcome();

	interface Deadline {
		@Default("Did not finish onboarding in time")
		Message kick();
	}

	interface Welcome {
		@Default("👋 Welcome")
		Message title();

		@Default("{member} made it through verification and unlocked the chat. Welcome!")
		Message description(String member);
	}
}
