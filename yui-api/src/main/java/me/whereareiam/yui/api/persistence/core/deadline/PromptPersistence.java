package me.whereareiam.yui.api.persistence.core.deadline;

import lombok.Value;
import lombok.With;
import me.whereareiam.yui.api.deadline.prompt.Prompt;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Keeps the prompts that are asked, with what each posted already, so that one carries on after a restart and posts
 * nothing twice.
 */
public interface PromptPersistence {
	/**
	 * @param prompt the prompt to keep, replacing the one of its key
	 */
	void save(@NotNull Stored prompt);

	/**
	 * @param key the prompt's key
	 */
	void remove(@NotNull String key);

	/**
	 * @return every kept prompt
	 */
	@NotNull List<Stored> all();

	/**
	 * One kept prompt and how far it got.
	 */
	@Value
	@With
	class Stored {
		/**
		 * The prompt as it was asked.
		 */
		@NotNull Prompt prompt;

		/**
		 * Whether its question was posted, or was given up on when it could not be.
		 */
		boolean asked;

		/**
		 * The message of its question, while it is posted.
		 */
		@Nullable Long message;

		/**
		 * How many of its reminders were posted.
		 */
		int reminded;
	}
}
