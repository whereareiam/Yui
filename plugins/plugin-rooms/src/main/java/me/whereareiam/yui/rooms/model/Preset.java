package me.whereareiam.yui.rooms.model;

import lombok.Value;
import org.jetbrains.annotations.NotNull;

/**
 * A setup a member saved by name.
 */
@Value
public class Preset {
	/**
	 * The most characters of a preset's name.
	 */
	public static final int NAME_LENGTH = 64;

	/**
	 * Its name, unique for the member with case ignored.
	 */
	@NotNull String name;

	@NotNull Setup setup;

	/**
	 * @param name a name as given
	 * @return the name as kept: trimmed and shortened
	 */
	public static @NotNull String cleanName(@NotNull String name) {
		String trimmed = name.strip();
		return trimmed.length() <= NAME_LENGTH ? trimmed : trimmed.substring(0, NAME_LENGTH);
	}
}
