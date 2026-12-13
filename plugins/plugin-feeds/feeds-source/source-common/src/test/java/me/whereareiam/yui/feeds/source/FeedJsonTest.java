package me.whereareiam.yui.feeds.source;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Reads what a service sends as JSON.
 */
class FeedJsonTest {
	@Test
	void aBody_IsRead_AndWhatTheModelLeavesOutIsSkipped() {
		Optional<Map> read = FeedJson.read("{\"full_name\": \"whereareiam/Yui\"}".getBytes(StandardCharsets.UTF_8), Map.class);

		assertEquals(Optional.of(Map.of("full_name", "whereareiam/Yui")), read);
	}

	@Test
	void aBodyThatIsNoJson_IsEmpty() {
		assertEquals(Optional.empty(), FeedJson.read("<html>".getBytes(StandardCharsets.UTF_8), Map.class));
	}
}
