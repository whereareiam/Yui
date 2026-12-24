package me.whereareiam.yui.onboarding.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;

/**
 * {@code messages/<locale>/journey.yml}: the conversation onboarding opens and the message of each of its steps.
 * {@code {mention}} is the member.
 */
@Messages("onboarding.journey")
public interface JourneyMessages {
	Conversation conversation();

	Welcome welcome();

	Languages languages();

	End end();

	Reminder reminder();

	/**
	 * The button of a step that goes on without an answer, in the steps of other plugins too.
	 */
	@Default("Not now")
	Message notNow();

	interface Conversation {
		/**
		 * The channel or thread's name; {@code {name}} is the member's name.
		 */
		@Default("onboarding-{name}")
		Message name(String name);

		@Default("{mention}, a few steps and you are in.")
		Message message(String mention);
	}

	interface Welcome {
		@Default("Welcome to the server")
		Message title();

		@Default({
				"Welcome {mention}! Before you can start chatting, pick the language you speak best.",
				"",
				"Click your language below, then continue."
		})
		Message description(String mention);

		/**
		 * Instead of the description, for a member who chose their language before.
		 */
		@Default({
				"Welcome {mention}! We have met before, so I will speak {language} with you.",
				"",
				"Continue, or pick another language below if you prefer."
		})
		Message known(String mention, String language);
	}

	interface Languages {
		@Default("More languages")
		Message title();

		@Default({
				"Pick every other language you understand, if any.",
				"",
				"Each one opens that language's channels to you. Continue when you are done."
		})
		Message description(String mention);
	}

	interface End {
		@Default("You're all set")
		Message title();

		@Default({
				"Thank you {mention}, you are verified and can join the conversation.",
				"",
				"Please read the server's rules before you start. Enjoy your time here!"
		})
		Message description(String mention);
	}

	/**
	 * Posted in the member's conversation after each quiet time of {@code follow-up.reminders}, as its conversation's
	 * reminders ({@code JourneyClosingTexts}).
	 */
	interface Reminder {
		@Default("Still there?")
		Message title();

		@Default({
				"{mention}, you are a few clicks from joining the server.",
				"",
				"Pick up where you left off on the message above."
		})
		Message description(String mention);

		/**
		 * The last reminder, when a deadline follows it; {@code {deadline}} is when it comes, as Discord shows a time.
		 */
		@Default({
				"{mention}, you are a few clicks from joining the server.",
				"",
				"Pick up where you left off on the message above before {deadline}."
		})
		Message last(String mention, String deadline);
	}
}
