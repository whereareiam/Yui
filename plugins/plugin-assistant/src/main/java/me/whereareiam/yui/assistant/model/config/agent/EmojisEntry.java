package me.whereareiam.yui.assistant.model.config.agent;

import lombok.Getter;
import lombok.Setter;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * {@code emojis} of an agent: which of the server's own emojis it may write, by name, and what they show.
 *
 * <pre>{@code
 * emojis:
 *   exclude: [old-logo]
 *   describe:
 *     yui-wave: "Yui waving hello"
 * }</pre>
 */
@Getter
@Setter
public class EmojisEntry {
	/**
	 * The emojis it may write, by name; every emoji of the server when empty.
	 */
	private @NotNull List<String> include = new ArrayList<>();

	/**
	 * The emojis it never writes, by name.
	 */
	private @NotNull List<String> exclude = new ArrayList<>();

	/**
	 * What an emoji shows, by name, told to the agent beside it.
	 */
	private @NotNull Map<String, String> describe = new LinkedHashMap<>();
}
