package me.whereareiam.yui.common.config.template;

import com.fasterxml.jackson.core.JsonProcessingException;
import lombok.RequiredArgsConstructor;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.configura.Configura;
import me.whereareiam.configura.merge.defaults.DefaultsProvider;
import me.whereareiam.yui.api.model.config.channels.AuthoritySettings;
import me.whereareiam.yui.api.model.type.Duration;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;


/**
 * The values an {@code authority.yml} setting takes when the file does not name it: operators confirm, more than 10
 * members losing access to one channel at once waits for them, and every member is checked hourly.
 */
@Component
@RequiredArgsConstructor
public class AuthorityTemplate implements DefaultsProvider<AuthoritySettings> {
	private final @NotNull Configura configura;

	@Override
	public AuthoritySettings supply(AuthoritySettings settings) {
		settings.setConfirmers(requirements("- audience: operator"));
		settings.setMassTake(10);
		settings.setCheckEvery(Duration.parse("1h"));

		return settings;
	}

	private Requirements requirements(String yaml) {
		try {
			return configura.mapper().readValue(yaml, Requirements.class);
		} catch (JsonProcessingException exception) {
			throw new IllegalStateException("Yui's own confirmers cannot be read", exception);
		}
	}
}
