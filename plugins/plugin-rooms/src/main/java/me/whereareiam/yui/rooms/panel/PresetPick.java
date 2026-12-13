package me.whereareiam.yui.rooms.panel;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Value;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;

/**
 * What an owner picked of a room's presets menu, or of the menu that deletes one: a preset to load, saving the current
 * setup, the menu of presets to delete, or a preset to delete. It travels as the value of the menu's option, such as
 * {@code load:Ranked}.
 *
 * <pre>{@code
 * new ActionMenu.Option(PresetPick.load("Ranked").value(), MESSAGES.load("Ranked"));
 * }</pre>
 */
@Value
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class PresetPick {
	@NotNull Kind kind;

	/**
	 * The preset's name, for {@link Kind#LOAD} and {@link Kind#FORGET}; null otherwise.
	 */
	@Nullable String preset;

	public static @NotNull PresetPick load(@NotNull String preset) {
		return new PresetPick(Kind.LOAD, preset);
	}

	public static @NotNull PresetPick save() {
		return new PresetPick(Kind.SAVE, null);
	}

	public static @NotNull PresetPick delete() {
		return new PresetPick(Kind.DELETE, null);
	}

	public static @NotNull PresetPick forget(@NotNull String preset) {
		return new PresetPick(Kind.FORGET, preset);
	}

	/**
	 * @param value an option's value, as {@link #value()} wrote it
	 * @return what it picks
	 * @throws IllegalArgumentException for a value no option of Rooms has
	 */
	@JsonCreator(mode = JsonCreator.Mode.DELEGATING)
	public static @NotNull PresetPick of(@NotNull String value) {
		int colon = value.indexOf(':');
		Kind kind = Kind.of(colon < 0 ? value : value.substring(0, colon));
		String preset = colon < 0 ? null : value.substring(colon + 1);
		if (kind.named != (preset != null)) throw new IllegalArgumentException("Not an option of Rooms' presets: " + value);

		return new PresetPick(kind, preset);
	}

	/**
	 * @return the preset's name, of a pick that names one
	 * @throws IllegalStateException for {@link Kind#SAVE} and {@link Kind#DELETE}, which name none
	 */
	public @NotNull String named() {
		if (preset == null) throw new IllegalStateException(kind + " names no preset");

		return preset;
	}

	/**
	 * @return the value of the option that picks it
	 */
	@JsonValue
	public @NotNull String value() {
		return preset == null ? kind.word : kind.word + ":" + preset;
	}

	/**
	 * What the owner picked.
	 */
	@AllArgsConstructor
	public enum Kind {
		/**
		 * A preset, loaded into the room.
		 */
		LOAD("load", true),
		/**
		 * Saving the room's setup as a preset, by a name the owner gives in a form.
		 */
		SAVE("save", false),
		/**
		 * The menu of presets to delete, in a reply.
		 */
		DELETE("delete", false),
		/**
		 * A preset, deleted.
		 */
		FORGET("forget", true);

		/**
		 * What starts an option's value.
		 */
		private final String word;

		/**
		 * Whether it names a preset.
		 */
		private final boolean named;

		private static Kind of(String word) {
			return Arrays.stream(values())
					.filter(kind -> kind.word.equals(word))
					.findFirst()
					.orElseThrow(() -> new IllegalArgumentException("Not an option of Rooms' presets: " + word));
		}
	}
}
