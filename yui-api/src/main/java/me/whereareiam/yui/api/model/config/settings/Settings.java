package me.whereareiam.yui.api.model.config.settings;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import net.dv8tion.jda.api.requests.GatewayIntent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.ZoneId;
import java.util.List;

/**
 * {@code settings.yml}: how Yui connects to Discord, the guild it serves, its default locale, the server's time zone, its
 * updater and where it listens for webhooks.
 *
 * <p>The token and the guild have no default: unset, they are {@code null} and Yui does not start.</p>
 *
 * <p>Values may name environment variables ({@code token: "${DISCORD_TOKEN}"}), so secrets stay out of the file.</p>
 */
@Getter
@Setter
public class Settings {
	private @Nullable String token;
	private @Nullable String guild;
	private @NotNull List<GatewayIntent> intents;
	private @NotNull DiscordLocale locale;

	/**
	 * The server's time zone, in which conditions about the time and the date hold and Yui tells the time.
	 */
	@JsonProperty("time-zone")
	private @NotNull ZoneId timeZone;
	private @NotNull UpdaterSettings updater;
	private @NotNull WebSettings web;
}
