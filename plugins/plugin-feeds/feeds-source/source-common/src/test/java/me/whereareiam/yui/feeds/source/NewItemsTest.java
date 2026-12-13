package me.whereareiam.yui.feeds.source;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tells what a source fetched that it has not seen before.
 */
class NewItemsTest {
	@Test
	void theFirstLook_FindsNothingNew() {
		assertEquals(List.of(), NewItems.of(List.of("a", "b"), Function.identity(), Set.of()));
	}

	@Test
	void aLaterLook_FindsWhatWasNotSeen_InTheOrderFetched() {
		assertEquals(List.of("c", "a"), NewItems.of(List.of("c", "b", "a"), Function.identity(), Set.of("b")));
	}
}
