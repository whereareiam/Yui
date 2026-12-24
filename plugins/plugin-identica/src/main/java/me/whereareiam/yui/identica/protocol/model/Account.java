package me.whereareiam.yui.identica.protocol.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Value;
import org.jetbrains.annotations.NotNull;

/**
 * An account of a network: its id there and the player's name.
 */
@Value
public class Account {
	@NotNull String id;
	@NotNull String name;

	@JsonCreator
	public Account(@JsonProperty(value = "id", required = true) @NotNull String id, @JsonProperty("name") @NotNull String name) {
		this.id = id;
		this.name = name == null ? id : name;
	}
}
