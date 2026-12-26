package me.whereareiam.yui.assistant.model.config;

import com.fasterxml.jackson.annotation.JsonCreator;
import lombok.Getter;
import lombok.Setter;
import org.jetbrains.annotations.NotNull;

/**
 * One model of a chain of {@code settings.yml}: written {@code provider/model} alone, or with how far it thinks there.
 *
 * <pre>{@code
 * chains:
 *   smart:
 *     - model: claude/claude-opus-5-6
 *       thinking: low
 *     - willow/gpt-6.2-sol
 * }</pre>
 */
@Getter
@Setter
public class ChainModelEntry {
	/**
	 * The model, written {@code provider/model}.
	 */
	private @NotNull String model = "";

	/**
	 * How far it thinks before it answers; as far as it does by itself when left out.
	 */
	private @NotNull ThinkingEntry thinking = new ThinkingEntry();

	/**
	 * Reads a model written alone.
	 *
	 * @param model the model, written {@code provider/model}
	 * @return the entry
	 */
	@JsonCreator(mode = JsonCreator.Mode.DELEGATING)
	public static @NotNull ChainModelEntry of(@NotNull String model) {
		ChainModelEntry entry = new ChainModelEntry();
		entry.setModel(model);

		return entry;
	}
}
