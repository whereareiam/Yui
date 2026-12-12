package me.whereareiam.yui.common.config.template;

import com.fasterxml.jackson.core.JsonProcessingException;
import lombok.RequiredArgsConstructor;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.configura.Configura;
import me.whereareiam.configura.merge.defaults.DefaultsProvider;
import me.whereareiam.yui.api.model.config.channels.Channels;
import me.whereareiam.yui.api.model.type.Duration;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;

/**
 * The values a {@code channels.yml} setting takes when the file does not name it: no channel is kept, operators confirm,
 * more than 10 members losing access to one channel at once waits for them, and every member is checked hourly.
 */
@Component
@RequiredArgsConstructor
public class ChannelsTemplate implements DefaultsProvider<Channels> {
	private final @NotNull Configura configura;

	@Override
	public Channels supply(Channels channels) {
		channels.setConfirmers(requirements("- audience: operator"));
		channels.setMassTake(10);
		channels.setCheckEvery(Duration.parse("1h"));
		channels.setCategories(new LinkedHashMap<>());
		channels.setChannels(new LinkedHashMap<>());

		return channels;
	}

	private Requirements requirements(String yaml) {
		try {
			return configura.mapper().readValue(yaml, Requirements.class);
		} catch (JsonProcessingException exception) {
			throw new IllegalStateException("Yui's own confirmers cannot be read", exception);
		}
	}
}
