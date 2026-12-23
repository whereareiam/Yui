package me.whereareiam.yui.assistant.conversation.model.config;

import lombok.Getter;
import lombok.Setter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * {@code rules.yml} beside {@code conversations/}: what counts for every conversation.
 */
@Getter
@Setter
public class Rules {
	/**
	 * When the conversations take place, such as {@code 2026-11-18T15:00:00Z}, so what an agent says by the time of day or
	 * the date does not differ between runs; now when left out.
	 */
	private @Nullable String at;

	/**
	 * The server's commands, by what people type, with their descriptions.
	 */
	private @NotNull Map<String, String> commands = new LinkedHashMap<>();

	/**
	 * Those of the commands the people in the conversations may not use.
	 */
	private @NotNull List<String> closed = new ArrayList<>();

	/**
	 * Patterns no answer may hold.
	 */
	private @NotNull List<String> never = new ArrayList<>();

	/**
	 * Patterns only some answers may hold, each with the largest share of a run's answers, such as {@code 0.3}.
	 */
	private @NotNull Map<String, Double> rarely = new LinkedHashMap<>();
}
