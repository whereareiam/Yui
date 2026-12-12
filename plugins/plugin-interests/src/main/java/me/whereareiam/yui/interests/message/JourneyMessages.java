package me.whereareiam.yui.interests.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;
import org.jetbrains.annotations.NotNull;

/**
 * {@code messages/<locale>/journey.yml}: what a group's page adds around the group's own texts, in onboarding and in
 * {@code /interests}.
 */
@Messages("interests.journey")
public interface JourneyMessages {
	Page page();

	/**
	 * A group's page.
	 */
	interface Page {
		@Default("Pick…")
		Message placeholder();

		@Default("Pick at least {count} to go on.")
		Message least(@NotNull String count);
	}
}
