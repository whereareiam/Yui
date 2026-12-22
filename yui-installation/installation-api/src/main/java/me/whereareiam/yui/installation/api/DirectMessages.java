package me.whereareiam.yui.installation.api;

import me.whereareiam.yui.installation.api.model.Server;
import org.jetbrains.annotations.NotNull;

/**
 * Which server a direct message with Yui belongs to. A member has one direct message with Yui however many servers
 * they share with it, so what they write there goes to the server that last opened a conversation in it, and to the
 * host's own server as long as none did.
 */
public interface DirectMessages {
	/**
	 * Gives a direct message to a server, whose events it is from now on.
	 *
	 * @param channel the direct message's channel id
	 * @param server  the server that opened a conversation in it
	 */
	void give(long channel, @NotNull Server server);

	/**
	 * @param channel the direct message's channel id
	 * @param server  a server
	 * @return whether the direct message belongs to it
	 */
	boolean belongs(long channel, @NotNull Server server);
}
