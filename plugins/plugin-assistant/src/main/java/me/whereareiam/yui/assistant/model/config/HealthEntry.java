package me.whereareiam.yui.assistant.model.config;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;
import me.whereareiam.yui.api.model.type.Duration;
import org.jetbrains.annotations.NotNull;

/**
 * {@code health} of {@code settings.yml}: how long a chain skips a provider or a model after it failed.
 */
@Getter
@Setter
public class HealthEntry {
	private @NotNull Duration down = Duration.ofMinutes(1);

	@JsonProperty("rate-limited")
	private @NotNull Duration rateLimited = Duration.ofMinutes(1);

	@JsonProperty("out-of-balance")
	private @NotNull Duration outOfBalance = Duration.ofMinutes(30);
}
