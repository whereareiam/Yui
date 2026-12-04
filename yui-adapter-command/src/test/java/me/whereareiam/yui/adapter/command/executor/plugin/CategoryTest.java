package me.whereareiam.yui.adapter.command.executor.plugin;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * The views of {@code /plugin} as its buttons name them: a button's payload finds the view it was drawn for.
 */
class CategoryTest {
	@Test
	void of_FindsEachViewByTheActionItsButtonsCarry() {
		for (Category category : Category.values()) assertEquals(category, Category.of(category.getAction()));
	}

	@Test
	void of_FindsNoViewForAnUnknownAction() {
		assertNull(Category.of("uninstall"));
		assertNull(Category.of("ENABLE"));
	}
}
