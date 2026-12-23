package me.whereareiam.yui.tickets.model;

import me.whereareiam.yui.api.atlas.MappedAtlas;
import me.whereareiam.yui.api.atlas.ref.ChannelRef;
import me.whereareiam.yui.api.authority.AccessEntry;
import me.whereareiam.yui.api.authority.type.AccessLevel;
import me.whereareiam.yui.api.config.ConfigPath;
import me.whereareiam.yui.api.type.ConfigurationType;
import me.whereareiam.yui.common.configuration.ConfiguraConfiguration;
import me.whereareiam.yui.common.configuration.ConfiguraReader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Reads {@code topics.yml} the way Yui reads it for the plugin.
 */
class TopicTest {
	@TempDir
	Path folder;

	private final ConfiguraReader reader = new ConfiguraReader(ConfiguraConfiguration.build(ConfigurationType.YAML, MappedAtlas::empty));

	@Test
	void aTopic_TakesItsSuggestionPlaceAndAccess() throws IOException {
		Files.writeString(folder.resolve("topics.yml"), """
				socialismus:
				  suggest:
				    - any:
				        - categories: ["50"]
				        - channels: ["51"]
				  access:
				    - level: moderate
				      requires: [ { role: "60" } ]
				    - level: read
				      requires: [ { role: "61" } ]
				general:
				  thread: "70"
				""");

		Map<String, Topic> topics = reader.readMap(ConfigPath.of(folder).resolve("topics"), Topic.class);
		Topic socialismus = topics.get("socialismus");
		Topic general = topics.get("general");

		assertEquals(List.of("socialismus", "general"), List.copyOf(new Topics(topics).all().keySet()));
		assertTrue(socialismus.isSuggested());
		assertNull(socialismus.getThread());
		assertEquals(List.of(AccessLevel.MODERATE, AccessLevel.READ), socialismus.getAccess().stream().map(AccessEntry::getLevel).toList());

		assertFalse(general.isSuggested());
		assertEquals(ChannelRef.of("70"), general.getThread());
		assertTrue(general.getAccess().isEmpty());
	}
}
