package me.whereareiam.yui.installation.server;

import me.whereareiam.yui.api.web.WebhookReceivers;
import me.whereareiam.yui.installation.api.model.Server;
import org.jetbrains.annotations.NotNull;

/**
 * Everything that runs for one server: its files, texts, panels, plugins and data.
 */
public interface ServerSpace extends AutoCloseable {
	@NotNull Server server();

	/**
	 * @return the webhook receivers of the plugins running there
	 */
	@NotNull WebhookReceivers webhooks();

	/**
	 * Reads its files again, as {@code /yui reload} there does.
	 */
	void reload();

	/**
	 * Learns that a person changed the languages they speak while in another server.
	 *
	 * @param person the person's user id
	 */
	void languagesChanged(long person);

	@Override
	void close();

	/**
	 * Opens the space of a server.
	 */
	interface Opening {
		/**
		 * @param server the server
		 * @return its running space
		 * @throws RuntimeException when it cannot start, such as for a broken file of its own
		 */
		@NotNull ServerSpace open(@NotNull Server server);
	}
}
