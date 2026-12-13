package me.whereareiam.yui.assistant.tool;

import me.whereareiam.parley.model.chat.ChatScope;
import me.whereareiam.parley.model.chat.Exchange;
import me.whereareiam.parley.model.chat.Speaker;
import me.whereareiam.parley.model.feature.Tool;
import me.whereareiam.parley.testing.TestArguments;
import me.whereareiam.yui.api.BuildConfig;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VersionFeatureTest {
	private static final Exchange EXCHANGE = new Exchange("1", ChatScope.channel("1"), new Speaker("1", "Ann"), "which version?");

	@Test
	void theTool_TellsYuisOwnVersionAndTakesNoInput() {
		Tool tool = new VersionFeature().contribute(EXCHANGE).getTools().getFirst();

		assertEquals("assistant_version", tool.getSpecification().name());
		assertTrue(tool.getSpecification().parameters() == null || tool.getSpecification().parameters().properties().isEmpty());
		assertEquals(BuildConfig.NAME + " " + BuildConfig.VERSION, tool.getAction().run(new TestArguments(Map.of())));
	}
}
