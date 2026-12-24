package me.whereareiam.yui.identica.protocol.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Value;
import org.jetbrains.annotations.NotNull;

/**
 * One linked account and whose it is.
 */
@Value
public class Link {
	long user;
	@NotNull Account account;

	@JsonCreator
	public Link(
			@JsonProperty(value = "user", required = true) long user,
			@JsonProperty(value = "account", required = true) @NotNull Account account
	) {
		this.user = user;
		this.account = account;
	}
}
