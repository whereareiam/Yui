package me.whereareiam.yui.example.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;

/**
 * {@code plugins/greeting/settings.yml}. Its fields are final: Yui reads the file through the constructor marked
 * {@code @JsonCreator}, and {@code new GreetingSettings()} holds the defaults.
 *
 * <pre>{@code
 * emoji: "👋"
 * }</pre>
 */
@Getter
public class GreetingSettings {
	/**
	 * Shown after every greeting.
	 */
	private final @NotNull String emoji;

	public GreetingSettings() {
		this("👋");
	}

	@JsonCreator
	public GreetingSettings(@JsonProperty("emoji") @NotNull String emoji) {
		this.emoji = emoji;
	}
}
