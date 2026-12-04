package me.whereareiam.yui.api.model.config.settings;

import lombok.Getter;
import lombok.Setter;
import net.dv8tion.jda.api.interactions.DiscordLocale;
import net.dv8tion.jda.api.requests.GatewayIntent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * {@code settings.yml}: how Yui connects to Discord, the guild it serves, its default locale and its updater.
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
	private @NotNull UpdaterSettings updater;
}
