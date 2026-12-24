package me.whereareiam.yui.identica.protocol.exchange;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.Builder;
import lombok.Value;
import org.jetbrains.annotations.NotNull;

import java.time.Duration;
import java.util.List;

/**
 * What one instance of a network sends: who it is, what it took of Yui's messages and its own messages.
 */
@Value
@Builder
public class NetworkRequest {
	/**
	 * What the network calls itself, for members to read.
	 */
	@NotNull String networkName;
	@NotNull String instance;
	/**
	 * A value of the instance's own for each start, by which a restarted one is known.
	 */
	@NotNull String run;
	/**
	 * How long Yui may hold the request while it has nothing to say; none for a request that only brings messages.
	 */
	@NotNull Duration patience;
	/**
	 * The ids of Yui's messages the instance took.
	 */
	@NotNull List<String> received;
	/**
	 * The instance's messages, each read on its own, so that one Yui cannot read spoils none beside it.
	 */
	@NotNull List<JsonNode> messages;
}
