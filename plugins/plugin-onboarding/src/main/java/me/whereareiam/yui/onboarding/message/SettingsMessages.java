package me.whereareiam.yui.onboarding.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;

/**
 * {@code messages/<locale>/settings.yml}: the texts of {@code settings.yml}'s choices, such as the reason of a kick
 * after the deadline.
 */
@Messages("onboarding.settings")
public interface SettingsMessages {
	Deadline deadline();

	interface Deadline {
		@Default("Did not finish onboarding in time")
		Message kick();
	}
}
