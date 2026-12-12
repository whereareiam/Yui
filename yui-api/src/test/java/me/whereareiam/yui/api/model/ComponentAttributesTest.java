package me.whereareiam.yui.api.model;

import me.whereareiam.yui.api.component.ComponentCheck;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ComponentAttributesTest {
	private static final Key<String> SESSION = Key.of("test.session", String.class);

	@Test
	void withoutOnlyFor_AnyoneMayUseTheComponent() {
		assertTrue(ComponentAttributes.builder().put(SESSION, "s").build().check().isEmpty());
	}

	@Test
	void onlyFor_KeepsTheCheckBesideTheValues() {
		ComponentCheck nobody = event -> false;
		ComponentAttributes attributes = ComponentAttributes.builder().put(SESSION, "s").onlyFor(nobody).build();

		assertEquals("s", attributes.get(SESSION).orElseThrow());
		assertSame(nobody, attributes.check().orElseThrow());
	}

	@Test
	void onlyForAUser_IsACheck() {
		assertTrue(ComponentAttributes.builder().onlyFor(42L).build().check().isPresent());
	}
}
