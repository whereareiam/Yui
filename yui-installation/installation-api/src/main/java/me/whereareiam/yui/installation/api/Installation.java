package me.whereareiam.yui.installation.api;

import me.whereareiam.yui.installation.api.model.Server;
import me.whereareiam.yui.installation.api.model.config.InstallationSettings;
import org.jetbrains.annotations.NotNull;

/**
 * The running Yui that a server's context is part of, with what all its servers share: one connection to Discord, one
 * database and one set of plugin jars.
 */
public interface Installation {
	/**
	 * The Spring profile of the context that serves the host's own server, which alone looks after the installation.
	 */
	String HOST = "host";

	/**
	 * The name of the transactions over what the installation stores about people, apart from those of a server's own
	 * tables.
	 */
	String TRANSACTIONS = "installationTransactions";

	/**
	 * @return the settings as last read
	 */
	@NotNull InstallationSettings settings();

	/**
	 * Reads the settings again, reloads every server but the host's own, whose reload asks for this, and starts those
	 * that could not start before.
	 */
	void reload();

	/**
	 * Tells the other servers that a person changed the languages they speak, which follow them everywhere.
	 *
	 * @param person the person's user id
	 * @param where  the server they changed them in, which knows already
	 */
	void languagesChanged(long person, @NotNull Server where);
}
