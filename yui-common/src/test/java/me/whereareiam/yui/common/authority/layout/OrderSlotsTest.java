package me.whereareiam.yui.common.authority.layout;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * What Yui keeps is put in its order in the places it holds; what it does not keep, such as roles above Yui's own,
 * stays where it is.
 */
class OrderSlotsTest {
	@Test
	void yuisOwn_TakeTheirOrderInTheSlotsTheyHold() {
		List<String> current = List.of("admins", "anvil", "members", "forgejo", "bots");

		assertEquals(List.of("admins", "forgejo", "members", "anvil", "bots"), OrderSlots.target(current, List.of("forgejo", "anvil")));
	}

	@Test
	void anEntityTheOrderLacks_IsLeftOut() {
		assertEquals(List.of("a", "b"), OrderSlots.target(List.of("a", "b"), List.of("new", "b")));
	}
}
