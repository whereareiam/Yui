package me.whereareiam.yui.interests.model;

import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.yui.api.config.ConfigId;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GroupsTest {
	@Test
	void groups_AreAskedByOrderThenByName() {
		Map<String, Group> files = new LinkedHashMap<>();
		files.put("software", group(20, 0, null, "yui"));
		files.put("reasons", group(10, 0, null, "development"));
		files.put("products", group(20, 0, null, "store"));

		assertEquals(List.of("reasons", "products", "software"), new Groups(files).ids());
	}

	@Test
	void anItem_IsFoundWithItsGroup() {
		Groups groups = new Groups(Map.of("software", group(0, 0, null, "yui")));

		assertEquals("software", groups.groupOf("yui").orElseThrow());
	}

	@Test
	void theSameItemInTwoGroups_IsRefused() {
		Map<String, Group> files = Map.of("reasons", group(0, 0, null, "yui"), "software", group(0, 0, null, "yui"));

		assertThrows(IllegalArgumentException.class, () -> new Groups(files));
	}

	@Test
	void aMinimumAboveWhatCanBePicked_IsRefused() {
		Map<String, Group> files = Map.of("reasons", group(0, 2, 1, "development", "administration"));

		assertThrows(IllegalArgumentException.class, () -> new Groups(files));
	}

	@Test
	void moreItemsThanAMenuHolds_AreRefused() {
		String[] items = IntStream.rangeClosed(0, Groups.MOST_ITEMS).mapToObj(index -> "item-" + index).toArray(String[]::new);
		Map<String, Group> files = Map.of("reasons", group(0, 0, null, items));

		assertThrows(IllegalArgumentException.class, () -> new Groups(files));
	}

	@Test
	void theMost_IsTheMaximumOrEveryItem() {
		assertEquals(1, group(0, 0, 1, "development", "administration").most());
		assertEquals(2, group(0, 0, null, "development", "administration").most());
	}

	private static Group group(int order, int min, Integer max, String... items) {
		Map<ConfigId, Item> offered = new LinkedHashMap<>();
		for (String item : items) offered.put(ConfigId.of(item), new Item(null, null));

		return new Group(order, Requirements.none(), min, max, offered);
	}
}
