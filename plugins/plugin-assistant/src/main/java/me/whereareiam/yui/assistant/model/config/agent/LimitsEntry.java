package me.whereareiam.yui.assistant.model.config.agent;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;
import me.whereareiam.yui.api.model.type.Duration;
import org.jetbrains.annotations.NotNull;

/**
 * {@code limits} of an agent: how often a member may ask it, and how many answers it gives a day, counted from
 * midnight UTC. Messages it only listens to and stays silent on do not count.
 */
@Getter
@Setter
public class LimitsEntry {
	private @NotNull Duration cooldown = Duration.ofSeconds(5);

	@JsonProperty("per-member")
	private int perMember = 100;

	@JsonProperty("per-agent")
	private int perAgent = 5000;
}
