package me.whereareiam.yui.installation.server;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.installation.api.Installation;
import me.whereareiam.yui.installation.api.model.Server;
import me.whereareiam.yui.installation.api.model.config.InstallationSettings;
import me.whereareiam.yui.installation.config.InstallationSettingsProvider;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

/**
 * The installation as its servers see it.
 */
@Component
@RequiredArgsConstructor
public class DefaultInstallation implements Installation {
	private final @NotNull InstallationSettingsProvider settings;
	private final @NotNull RunningServers servers;

	@Override
	public @NotNull InstallationSettings settings() {
		return settings.get();
	}

	@Override
	public void reload() {
		settings.reload();
		servers.all().stream().filter(space -> !space.server().isHost()).forEach(ServerSpace::reload);
		servers.settle();
	}

	@Override
	public void languagesChanged(long person, @NotNull Server where) {
		servers.all().stream()
				.filter(space -> space.server().getId() != where.getId())
				.forEach(space -> space.languagesChanged(person));
	}
}
