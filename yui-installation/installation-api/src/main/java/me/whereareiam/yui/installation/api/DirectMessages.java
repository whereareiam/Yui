package me.whereareiam.yui.installation.api;

import me.whereareiam.yui.installation.api.model.Server;
import org.jetbrains.annotations.NotNull;

/**
 * Which server a direct message with Yui belongs to. A member has one direct message with Yui however many servers
 * they share with it, so what they write there goes to the server that last opened a conversation in it, and to the
 * host's own server as long as none did. A single message a server sent there, a note, stays that server's: a button
 * under it is used in the server that sent it, whoever the direct message belongs to.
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

	/**
	 * Gives a note to a server, which hears of the use of what is under it.
	 *
	 * @param message the id of a message in a direct message
	 * @param server  the server that sent it
	 */
	void giveNote(long message, @NotNull Server server);

	/**
	 * @param channel the direct message's channel id
	 * @param message the id of a message in it
	 * @param server  a server
	 * @return whether the use of a button or menu under the message is the server's: the one that sent it as a note, or
	 * the one the direct message belongs to when none did
	 */
	boolean belongs(long channel, long message, @NotNull Server server);
}
