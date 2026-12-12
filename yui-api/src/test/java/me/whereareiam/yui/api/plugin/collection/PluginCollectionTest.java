package me.whereareiam.yui.api.plugin.collection;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PluginCollectionTest {
	@Test
	void plugins_AreKeptInTheOrderTheyCame() {
		PluginCollection<String> collection = new PluginCollection<>(String.class);

		collection.register("tickets", List.of("open", "close"));
		collection.register("faq", List.of("answer"));

		assertEquals(
				List.of(
						new CollectedBean<>("tickets", "open"),
						new CollectedBean<>("tickets", "close"),
						new CollectedBean<>("faq", "answer")
				),
				collection.all()
		);
	}

	@Test
	void anUnregisteredPlugin_LeavesOnlyItsOwn() {
		PluginCollection<String> collection = new PluginCollection<>(String.class);
		collection.register("tickets", List.of("open"));
		collection.register("faq", List.of("answer"));

		collection.unregister("tickets");
		collection.unregister("reports");

		assertEquals(List.of(new CollectedBean<>("faq", "answer")), collection.all());
	}

	@Test
	void aPluginRegisteredTwice_IsRefused() {
		PluginCollection<String> collection = new PluginCollection<>(String.class);
		collection.register("tickets", List.of("open"));

		assertThrows(IllegalStateException.class, () -> collection.register("tickets", List.of("close")));
	}
}
