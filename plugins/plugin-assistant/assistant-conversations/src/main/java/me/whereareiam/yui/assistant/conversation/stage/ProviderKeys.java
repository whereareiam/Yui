package me.whereareiam.yui.assistant.conversation.stage;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import me.whereareiam.configura.Configura;
import me.whereareiam.yui.api.config.ConfigPath;
import me.whereareiam.yui.assistant.model.config.AssistantSettings;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

/**
 * Reads {@code settings.yml} with the providers' keys given to it. Yui takes them from its environment, which every process
 * of the same user can read, so a run on somebody's machine is handed them instead.
 */
@RequiredArgsConstructor
final class ProviderKeys {
	private final @NotNull Map<String, String> keys;

	@NotNull AssistantSettings settings(@NotNull Configura configura, @NotNull ConfigPath files) {
		JsonNode settings = configura.readNode(files.resolve("settings").getLayers());
		settings.path("providers").properties().forEach(provider -> give(provider.getKey(), (ObjectNode) provider.getValue()));

		try {
			return configura.mapper().treeToValue(settings, AssistantSettings.class);
		} catch (JsonProcessingException exception) {
			throw new IllegalArgumentException("settings.yml does not fit: " + exception.getOriginalMessage(), exception);
		}
	}

	private void give(String provider, ObjectNode settings) {
		String key = settings.path("key").asText();
		if (!key.startsWith("${")) return;

		String name = key.substring(2, key.length() - 1);
		if (!keys.containsKey(name)) throw new IllegalArgumentException("The provider " + provider + " needs the key " + name);

		settings.put("key", keys.get(name));
	}
}
