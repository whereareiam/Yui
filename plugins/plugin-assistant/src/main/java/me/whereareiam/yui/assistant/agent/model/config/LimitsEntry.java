package me.whereareiam.yui.assistant.agent.model.config;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;
import me.whereareiam.yui.api.model.type.Duration;
import org.jetbrains.annotations.NotNull;

/**
 * {@code limits} of an agent: how often a member may ask it, and how many answers and tokens a day it gives a member
 * and in all, a day starting with the first use and kept over restarts. Messages it only listens to and stays silent
 * on count only their tokens. A token read from the provider's cache counts a tenth, every other one in full.
 */
@Getter
@Setter
public class LimitsEntry {
	private @NotNull Duration cooldown = Duration.ofSeconds(5);

	@JsonProperty("per-member")
	private int perMember = 100;

	@JsonProperty("per-agent")
	private int perAgent = 5000;

	/**
	 * Tokens a member's questions may take a day, read and written, tools included; those read from the provider's cache
	 * count a tenth.
	 */
	@JsonProperty("tokens-per-member")
	private int tokensPerMember = 50_000;

	/**
	 * Tokens the agent may take a day, counted the same way.
	 */
	@JsonProperty("tokens-per-agent")
	private int tokensPerAgent = 2_000_000;
}
