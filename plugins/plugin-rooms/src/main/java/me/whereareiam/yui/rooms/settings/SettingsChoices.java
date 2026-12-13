package me.whereareiam.yui.rooms.settings;

import lombok.Value;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;

/**
 * What a room's Settings offer its owner to pick from: the roles they hold, the languages the server offers and the
 * members in the room, with the owner's name for the room's name until they give it one.
 */
@Value
public class SettingsChoices {
	@NotNull String ownerName;

	/**
	 * The roles the owner may pick, by id, with their names.
	 */
	@NotNull Map<Long, String> roles;

	@NotNull List<DiscordLocale> languages;

	/**
	 * The members the room may pass to, by user id, with their names.
	 */
	@NotNull Map<Long, String> heirs;
}
