package me.whereareiam.yui.rooms.model;

import lombok.Builder;
import lombok.Singular;
import lombok.Value;
import me.whereareiam.yui.rooms.type.Admission;
import me.whereareiam.yui.rooms.type.Departure;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/**
 * How a room is set up: what its owner chooses in Settings, what a member's next room starts from and what a preset
 * keeps. It never changes; a change makes a new one.
 */
@Value
@Builder(toBuilder = true)
public class Setup {
	/**
	 * The most members a room holds, Discord's limit.
	 */
	public static final int MOST_MEMBERS = 99;

	/**
	 * The most characters of a room's own name.
	 */
	public static final int NAME_LENGTH = 80;

	/**
	 * What follows the room's word in its name ({@code Room · <name>}); null for the owner's name.
	 */
	@Nullable String name;

	/**
	 * The most members in it, from 1 to {@value #MOST_MEMBERS}; 0 for no limit.
	 */
	int limit;

	@NotNull Admission admission;

	/**
	 * The roles of {@link Admission#ROLES}, by id.
	 */
	@Singular
	@NotNull Set<Long> roles;

	/**
	 * The languages of {@link Admission#LANGUAGES}.
	 */
	@Singular
	@NotNull Set<DiscordLocale> languages;

	/**
	 * Whether members who may not join still see the room.
	 */
	boolean visible;

	@NotNull Departure departure;

	/**
	 * The member of {@link Departure#PASS_TO}, by user id; 0 for none.
	 */
	long heir;

	/**
	 * @param departure what happens when the owner leaves, the server's default
	 * @param limit     the most members, the server's default
	 * @return the setup of a member's first room
	 */
	public static @NotNull Setup first(@NotNull Departure departure, int limit) {
		return Setup.builder()
				.limit(clampLimit(limit))
				.admission(Admission.EVERYONE)
				.visible(true)
				.departure(departure)
				.build();
	}

	/**
	 * @param limit a limit as given
	 * @return the limit Discord takes, 0 for none
	 */
	public static int clampLimit(int limit) {
		return Math.clamp(limit, 0, MOST_MEMBERS);
	}

	/**
	 * @param name a name as given
	 * @return the name as kept: trimmed and shortened, null when blank
	 */
	public static @Nullable String cleanName(@Nullable String name) {
		if (name == null || name.isBlank()) return null;

		String trimmed = name.strip();
		return trimmed.length() <= NAME_LENGTH ? trimmed : trimmed.substring(0, NAME_LENGTH);
	}
}
