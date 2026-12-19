package me.whereareiam.yui.feeds.source;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * What a service sent, as an event's details by dotted path.
 */
class FeedDetailsTest {
	@Test
	void values_AreNamedByTheirPath_AndListsAreJoined() {
		Map<String, String> details = FeedDetails.of("""
				{"action": "closed", "issue": {"number": 42, "draft": false, "milestone": {"title": "1.9.0"},
				"labels": [{"name": "bug"}, {"name": "forms"}], "assignees": [], "body": null},
				"tags": ["a", "b"], "html-url": "left out", "": "left out"}
				""".getBytes(StandardCharsets.UTF_8));

		assertEquals("closed", details.get("action"));
		assertEquals("42", details.get("issue.number"));
		assertEquals("false", details.get("issue.draft"));
		assertEquals("1.9.0", details.get("issue.milestone.title"));
		assertEquals("bug, forms", details.get("issue.labels.name"));
		assertEquals("a, b", details.get("tags"));
		assertEquals(6, details.size());
	}

	@Test
	void somethingElseThanJson_HasNoDetails() {
		assertEquals(Map.of(), FeedDetails.of("<html>".getBytes(StandardCharsets.UTF_8)));
	}
}
