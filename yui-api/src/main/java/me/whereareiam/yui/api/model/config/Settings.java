package me.whereareiam.yui.api.model.config;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import org.jetbrains.annotations.NotNull;

import java.time.ZoneId;

/**
 * What {@code settings.yml} says about one server: its default locale and its time zone. A server's own file sets them
 * over the shared one.
 */
@Getter
@Setter
public class Settings {
	private @NotNull DiscordLocale locale;
	/**
	 * The server's time zone, in which conditions about the time and the date hold and Yui tells the time.
	 */
	@JsonProperty("time-zone")
	private @NotNull ZoneId timeZone;
}
