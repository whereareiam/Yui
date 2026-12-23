package me.whereareiam.yui.assistant.agent.standing.model.config;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;
import me.whereareiam.yui.api.model.type.Duration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * {@code standing.grudges} of an agent: how points below zero heal, by themselves over time and by an apology it accepts.
 *
 * <pre>{@code
 * grudges:
 *   fade: 5
 *   forgiven: cold
 *   forgive-every: 1d
 * }</pre>
 */
@Getter
@Setter
public class GrudgeEntry {
	/**
	 * How many points a grudge loses in a day, up to 0.
	 */
	private int fade;

	/**
	 * The band of {@code bands} an accepted apology lifts a member to from a lower one; without it, an apology only counts as
	 * kind words.
	 */
	private @Nullable String forgiven;

	/**
	 * How long after an accepted apology the agent accepts none from the same member.
	 */
	@JsonProperty("forgive-every")
	private @NotNull Duration forgiveEvery = Duration.ofDays(1);
}
