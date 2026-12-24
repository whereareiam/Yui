package me.whereareiam.yui.identica.protocol.signature;

import lombok.Value;
import org.jetbrains.annotations.NotNull;

/**
 * What stands beside a body in its headers and is signed with it: the network, the time and a value used once.
 */
@Value
public class Stamp {
	@NotNull String network;
	/**
	 * When it was signed, in Unix milliseconds.
	 */
	long time;
	@NotNull String nonce;
}
