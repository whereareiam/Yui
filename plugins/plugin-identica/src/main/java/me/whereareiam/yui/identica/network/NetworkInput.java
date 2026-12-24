package me.whereareiam.yui.identica.network;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Value;
import org.jetbrains.annotations.Nullable;

/**
 * What an action takes: the network it is about, which may be left out while the server has one.
 */
@Value
public class NetworkInput {
	/**
	 * The network's id in {@code settings.yml}.
	 */
	@Nullable String network;

	@JsonCreator
	public NetworkInput(@JsonProperty("network") @Nullable String network) {
		this.network = network;
	}
}
