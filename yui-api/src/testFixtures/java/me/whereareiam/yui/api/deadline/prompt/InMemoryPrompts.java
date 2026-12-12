package me.whereareiam.yui.api.deadline.prompt;

import org.jetbrains.annotations.NotNull;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * {@link Prompts} for the tests of Yui and its plugins: keeps the prompts that are asked, by key, and never posts or
 * runs anything; a test reads them.
 */
public final class InMemoryPrompts implements Prompts {
	private final Map<String, Prompt> asked = new LinkedHashMap<>();

	@Override
	public void ask(@NotNull Prompt prompt) {
		asked.put(prompt.getKey(), prompt);
	}

	@Override
	public boolean cancel(@NotNull String key) {
		return asked.remove(key) != null;
	}

	@Override
	public boolean isAsked(@NotNull String key) {
		return asked.containsKey(key);
	}

	/**
	 * @param key a prompt's key
	 * @return the prompt, while it is asked
	 */
	public @NotNull Optional<Prompt> find(@NotNull String key) {
		return Optional.ofNullable(asked.get(key));
	}
}
