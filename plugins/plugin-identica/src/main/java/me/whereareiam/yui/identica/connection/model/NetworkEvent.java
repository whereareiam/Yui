package me.whereareiam.yui.identica.connection.model;

import me.whereareiam.yui.identica.protocol.model.NetworkMessage;
import org.jetbrains.annotations.NotNull;

/**
 * Something a network did, for the parts of the plugin it concerns. A network's messages are told one after the other.
 */
public sealed interface NetworkEvent {
	/**
	 * @return the network's id
	 */
	@NotNull String network();

	/**
	 * The first instance of the network came online.
	 */
	record Connected(@NotNull String network) implements NetworkEvent {
	}

	/**
	 * An instance said something that is no answer.
	 */
	record Told(@NotNull String network, @NotNull String instance, @NotNull NetworkMessage message) implements NetworkEvent {
	}
}
