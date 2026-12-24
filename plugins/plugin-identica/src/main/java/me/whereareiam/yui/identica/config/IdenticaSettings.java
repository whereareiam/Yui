package me.whereareiam.yui.identica.config;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import me.whereareiam.yui.api.config.ConfigId;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * {@code plugins/identica/settings.yml}: the networks connected to the server, by id, and the embeds the messages are
 * drawn with.
 *
 * <pre>{@code
 * networks:
 *   lantern:
 *     key: "${IDENTICA_LANTERN_KEY}"
 *     channel: minecraft
 *     head: "https://mc-heads.net/avatar/{name}/96"
 * embeds:
 *   account: { overview: primary, blocked: error, password: warning }
 *   login: { question: warning, confirmed: success, refused: error }
 * }</pre>
 */
@Getter
public class IdenticaSettings {
	private static final int LONGEST_ID = 32;

	/**
	 * The networks by id, in the file's order.
	 */
	private final @NotNull Map<String, NetworkSettings> networks;

	private final @NotNull MessageEmbeds embeds;

	public IdenticaSettings() {
		this(null, null);
	}

	/**
	 * @throws IllegalArgumentException when a network's id is longer than Identica takes
	 */
	@JsonCreator
	public IdenticaSettings(
			@JsonProperty("networks") @Nullable Map<ConfigId, NetworkSettings> networks,
			@JsonProperty("embeds") @Nullable MessageEmbeds embeds
	) {
		Map<String, NetworkSettings> named = new LinkedHashMap<>();
		if (networks != null) networks.forEach((name, network) -> named.put(name.toString(), network));
		named.keySet().stream().filter(name -> name.length() > LONGEST_ID).findFirst().ifPresent(name -> {
			throw new IllegalArgumentException("The network's id " + name + " is longer than " + LONGEST_ID + " characters");
		});

		this.networks = Collections.unmodifiableMap(named);
		this.embeds = Objects.requireNonNullElseGet(embeds, MessageEmbeds::new);
	}

	/**
	 * @param id a network's id
	 * @return its settings
	 */
	public @NotNull Optional<NetworkSettings> network(@NotNull String id) {
		return Optional.ofNullable(networks.get(id));
	}
}
