package me.whereareiam.yui.installation.server;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.config.ConfigId;
import me.whereareiam.yui.api.config.ConfigPath;
import me.whereareiam.yui.installation.api.model.Server;
import me.whereareiam.yui.installation.api.model.config.InstallationSettings;
import me.whereareiam.yui.installation.api.type.Admission;
import me.whereareiam.yui.installation.config.InstallationSettingsProvider;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Which servers Yui serves, and what it knows of each before its space opens: the name {@code settings.yml} gives it
 * and where its files lie. The host's own server keeps its data in Yui's folder; each other has
 * {@code servers/<name>/}, or {@code servers/<id>/} without a name.
 */
@Component
@RequiredArgsConstructor
public class ServerAdmission {
	private final @NotNull InstallationSettingsProvider settings;
	private final @NotNull Path data;

	/**
	 * @param guild a guild Yui is in
	 * @return the server as Yui serves it, or empty when it does not
	 * @throws IllegalStateException when the settings give the server two names
	 */
	public @NotNull Optional<Server> admitted(long guild) {
		InstallationSettings current = settings.get();
		String id = Long.toUnsignedString(guild);
		boolean host = id.equals(current.getGuild());
		Optional<String> name = name(current.getServers(), id);
		if (current.getAdmit() == Admission.LISTED && !host && name.isEmpty()) return Optional.empty();

		String called = name.orElse(id);
		Path own = data.resolve("servers").resolve(called);

		return Optional.of(Server.builder()
				.id(guild)
				.name(called)
				.host(host)
				.files(ConfigPath.of(data, own))
				.data(host ? data : own)
				.build());
	}

	private static Optional<String> name(Map<ConfigId, String> servers, String id) {
		List<String> names = servers.entrySet().stream()
				.filter(entry -> id.equals(entry.getValue()))
				.map(entry -> entry.getKey().toString())
				.toList();
		if (names.size() > 1) throw new IllegalStateException("settings.yml names the server " + id + " more than once: " + names);

		return names.stream().findFirst();
	}
}
