package me.whereareiam.yui.installation.api;

import org.jetbrains.annotations.NotNull;

import java.util.Map;

/**
 * Stores which server each direct message belongs to.
 */
public interface DirectMessagePersistence {
	/**
	 * @return the id of the server each direct message belongs to, by the direct message's channel id
	 */
	@NotNull Map<Long, Long> load();

	/**
	 * @param channel the direct message's channel id
	 * @param server  the id of the server it belongs to from now on
	 */
	void save(long channel, long server);
}
