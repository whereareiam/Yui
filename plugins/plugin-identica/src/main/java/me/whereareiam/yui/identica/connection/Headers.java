package me.whereareiam.yui.identica.connection;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

/**
 * The headers of a request and its answer.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class Headers {
	static final String NETWORK = "Identica-Network";
	static final String TIME = "Identica-Time";
	static final String NONCE = "Identica-Nonce";
	static final String SIGNATURE = "Identica-Signature";
}
