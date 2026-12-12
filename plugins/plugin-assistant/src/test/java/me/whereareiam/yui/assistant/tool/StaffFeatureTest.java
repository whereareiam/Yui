package me.whereareiam.yui.assistant.tool;

import me.whereareiam.parley.model.chat.ChatScope;
import me.whereareiam.parley.model.chat.Exchange;
import me.whereareiam.parley.model.chat.Speaker;
import me.whereareiam.parley.testing.TestArguments;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StaffFeatureTest {
	@Test
	void anOffer_KeepsTheQuestionForTheButtons() {
		StaffFeature staff = new StaffFeature();
		assertEquals(Optional.empty(), staff.offered());

		staff.contribute(new Exchange("1", ChatScope.thread("1"), new Speaker("1", "Ann"), "?")).getTools().getFirst().getAction()
				.run(new TestArguments(Map.of("summary", "Asks for the server IP")));

		assertEquals(Optional.of("Asks for the server IP"), staff.offered());
	}
}
