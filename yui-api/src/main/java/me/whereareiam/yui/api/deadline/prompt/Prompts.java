package me.whereareiam.yui.api.deadline.prompt;

import org.jetbrains.annotations.NotNull;

/**
 * Asks {@link Prompt}s: a question with answers on a stored deadline, with reminders before it. A prompt and what it
 * already posted are kept, so after a restart it carries on where it was and sends nothing twice.
 *
 * <pre>{@code
 * prompts.ask(prompt);          // asks it, in place of the prompt with its key and what that one posted
 * prompts.cancel(prompt.getKey()); // someone wrote: the question is taken back and nothing more runs
 * }</pre>
 *
 * <p>A plugin's own {@code Prompts} qualifies a key and the actions without an id with the plugin's.</p>
 */
public interface Prompts {
	/**
	 * Asks a prompt, in place of the one with its key, whose question is taken back.
	 *
	 * @param prompt the prompt
	 */
	void ask(@NotNull Prompt prompt);

	/**
	 * Calls a prompt off: its question is taken back, and neither its reminders nor its default action run.
	 *
	 * @param key the prompt's key
	 * @return false when no prompt had the key
	 */
	boolean cancel(@NotNull String key);

	/**
	 * @param key a prompt's key
	 * @return whether it is asked and has not ended
	 */
	boolean isAsked(@NotNull String key);
}
