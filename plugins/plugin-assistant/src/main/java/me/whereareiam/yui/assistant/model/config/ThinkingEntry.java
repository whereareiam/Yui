package me.whereareiam.yui.assistant.model.config;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonSetter;
import lombok.Getter;
import lombok.Setter;
import me.whereareiam.parley.model.provider.Thinking;
import me.whereareiam.parley.type.Effort;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;

/**
 * How far a model of a chain thinks before it answers: an effort alone, or with the room for it.
 *
 * <pre>{@code
 * thinking: off
 * thinking: { effort: low, room: 8192 }
 * }</pre>
 */
@Getter
@Setter
public class ThinkingEntry {
	private static final String YAML_OFF = "false";

	/**
	 * How much work the model puts into an answer, written {@code default}, {@code off}, {@code low}, {@code medium},
	 * {@code high}, {@code xhigh} or {@code max}.
	 */
	private @NotNull Effort effort = Effort.MODEL_DEFAULT;

	/**
	 * The tokens it may think, on top of the answer's most.
	 */
	private int room = Thinking.DEFAULT_ROOM;

	/**
	 * Reads an effort written alone.
	 *
	 * @param word the effort's word
	 * @return the entry, with the default room
	 * @throws IllegalArgumentException when no effort has the word
	 */
	@JsonCreator(mode = JsonCreator.Mode.DELEGATING)
	public static @NotNull ThinkingEntry of(@NotNull String word) {
		ThinkingEntry entry = new ThinkingEntry();
		entry.effort(word);

		return entry;
	}

	/**
	 * Reads {@code off} written alone, which YAML takes for {@code false}.
	 *
	 * @param thinks what YAML read
	 * @return the entry
	 * @throws IllegalArgumentException when it is not {@code false}, which names no effort
	 */
	@JsonCreator(mode = JsonCreator.Mode.DELEGATING)
	public static @NotNull ThinkingEntry of(boolean thinks) {
		return of(String.valueOf(thinks));
	}

	/**
	 * Reads the effort; {@code false} is {@code off}, as YAML reads it.
	 *
	 * @param word the effort's word
	 * @throws IllegalArgumentException when no effort has the word
	 */
	@JsonSetter("effort")
	public void effort(@NotNull String word) {
		String written = word.equals(YAML_OFF) ? Effort.OFF.getWord() : word;
		effort = Arrays.stream(Effort.values())
				.filter(known -> known.getWord().equals(written))
				.findFirst()
				.orElseThrow(() -> new IllegalArgumentException("There is no effort '" + word + "'; the efforts are "
						+ Arrays.stream(Effort.values()).map(Effort::getWord).toList()));
	}
}
