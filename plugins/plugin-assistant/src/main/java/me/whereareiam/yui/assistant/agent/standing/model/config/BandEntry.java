package me.whereareiam.yui.assistant.agent.standing.model.config;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;
import org.jetbrains.annotations.NotNull;

/**
 * A band of an agent's standing: the points up to {@code up-to}, and how it talks to a member with them.
 */
@Getter
@Setter
public class BandEntry {
	private @NotNull String name = "";

	@JsonProperty("up-to")
	private int upTo;

	private @NotNull String instruction = "";
}
