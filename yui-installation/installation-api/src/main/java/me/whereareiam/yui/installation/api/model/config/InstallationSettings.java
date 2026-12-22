package me.whereareiam.yui.installation.api.model.config;

import lombok.Getter;
import lombok.Setter;
import me.whereareiam.yui.api.config.ConfigId;
import me.whereareiam.yui.installation.api.type.Admission;
import net.dv8tion.jda.api.requests.GatewayIntent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

/**
 * What {@code settings.yml} says about the installation, whichever servers it serves: how Yui connects to Discord,
 * which servers it serves, its updater and where it listens for webhooks. What a server may set for itself is in
 * {@link me.whereareiam.yui.api.model.config.Settings}, read from the same file and the server's own.
 *
 * <p>The token and the guild have no default: unset, they are {@code null} and Yui does not start.</p>
 *
 * <p>Values may name environment variables ({@code token: "${DISCORD_TOKEN}"}), so secrets stay out of the file.</p>
 */
@Getter
@Setter
public class InstallationSettings {
	private @Nullable String token;
	/**
	 * The host's own server, whose staff also look after the installation: update notices go there, and its reload
	 * reloads every server.
	 */
	private @Nullable String guild;
	private @NotNull Admission admit;
	/**
	 * The names of servers, by which their folders and webhook addresses are called, and their ids.
	 */
	private @NotNull Map<ConfigId, String> servers;
	private @NotNull List<GatewayIntent> intents;
	private @NotNull UpdaterSettings updater;
	private @NotNull WebSettings web;
}
