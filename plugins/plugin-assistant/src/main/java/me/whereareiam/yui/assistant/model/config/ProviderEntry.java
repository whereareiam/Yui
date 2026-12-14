package me.whereareiam.yui.assistant.model.config;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;
import me.whereareiam.yui.api.model.type.Duration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * One provider of {@code settings.yml}: an account at an API, by its name. Its key is written as a reference to an
 * environment variable, never as the key itself.
 *
 * <pre>{@code
 * willow:
 *   protocol: openai
 *   url: https://api.hiwillow.tech/v1
 *   key: "${WILLOW_KEY}"
 *   balance-markers: ["insufficient balance"]
 * }</pre>
 */
@Getter
@Setter
public class ProviderEntry {
	/**
	 * The protocol its API speaks: {@code anthropic} or {@code openai} for chat models, {@code typesafe} for judges.
	 */
	private @NotNull String protocol = "openai";

	/**
	 * The API's address, or {@code null} for the protocol's own.
	 */
	private @Nullable String url;

	private @NotNull String key = "";
	private @NotNull Duration timeout = Duration.ofMinutes(2);

	@JsonProperty("max-tokens")
	private int maxTokens = 4096;

	/**
	 * How many tokens its models may think before they answer, on top of the answer's most, where the protocol lets
	 * them; 0 for no thinking.
	 */
	private int thinking;

	/**
	 * Words in an error's body that mean the balance ran out, besides those the protocol knows.
	 */
	@JsonProperty("balance-markers")
	private @NotNull List<String> balanceMarkers = new ArrayList<>();
}
