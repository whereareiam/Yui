package me.whereareiam.yui.common.server;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.Reloadable;
import me.whereareiam.yui.installation.api.Installation;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Reloads the installation, and with it every other server, when the host's own server reloads.
 */
@Component
@Profile(Installation.HOST)
@RequiredArgsConstructor
class InstallationReload implements Reloadable {
	private final @NotNull Installation installation;

	@Override
	public void reload() {
		installation.reload();
	}

	@Override
	public @NotNull Stage stage() {
		return Stage.FILE;
	}
}
