package me.whereareiam.yui.feeds.source;

import lombok.Builder;
import lombok.Getter;
import lombok.Singular;
import lombok.extern.jackson.Jacksonized;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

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
	void aKeyThatIsNull_ReadsLikeOneThatIsNotThere() {
		Run run = FeedJson.read("{\"state\": null, \"labels\": null, \"title\": null}".getBytes(StandardCharsets.UTF_8), Run.class)
				.orElseThrow();

		assertEquals("unknown", run.getState());
		assertEquals(List.of(), run.getLabels());
		assertNull(run.getTitle());
	}

	@Test
	void aBodyThatIsNoJson_IsEmpty() {
		assertEquals(Optional.empty(), FeedJson.read("<html>".getBytes(StandardCharsets.UTF_8), Map.class));
	}

	@Getter
	@Builder
	@Jacksonized
	static final class Run {
		@Builder.Default
		private final @NotNull String state = "unknown";
		@Singular
		private final @NotNull List<String> labels;
		private final @Nullable String title;
	}
}
