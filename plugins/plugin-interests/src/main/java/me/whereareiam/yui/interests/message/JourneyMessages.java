package me.whereareiam.yui.interests.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;

/**
 * {@code messages/<locale>/journey.yml}: the topics step of onboarding and the menu's placeholder.
 */
@Messages("interests.journey")
public interface JourneyMessages {
	Topics topics();

	interface Topics {
		@Default("What brings you here?")
		Message title();

		@Default({
				"Pick the topics you are here for, as many as you like or none.",
				"",
				"Each one opens its channels to you. You can change them later with `/topics`."
		})
		Message description();

		@Default("Pick topics…")
		Message placeholder();
	}
}
