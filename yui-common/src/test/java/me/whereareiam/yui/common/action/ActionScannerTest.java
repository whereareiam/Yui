package me.whereareiam.yui.common.action;

import me.whereareiam.chassis.ExtensionContext;
import me.whereareiam.chassis.model.ExtensionDescriptor;
import me.whereareiam.yui.api.action.ActionContext;
import me.whereareiam.yui.api.annotation.Action;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.GenericApplicationContext;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Finds the actions of a context, Yui's or a plugin's, and names a plugin's with its id.
 */
class ActionScannerTest {
	private final ActionRegistry registry = new ActionRegistry();
	private final ActionScanner scanner = new ActionScanner(new GenericApplicationContext(), registry);

	@Test
	void scan_OffersYuisOwnActionsUnderTheirNames() {
		scanner.scan(context(null, Actions.class));

		ActionRegistry.Offered<?> open = registry.find("open").orElseThrow();
		assertEquals(Topic.class, open.getInput());
		assertFalse(registry.find("ping").orElseThrow().takesInput());
		assertEquals("actions.open.label", ActionRegistry.label(open.qualified()).getKey());
	}

	@Test
	void scan_NamesAPluginsActionsWithItsId() {
		scanner.scan(context("tickets", Actions.class));

		ActionRegistry.Offered<?> open = registry.find("tickets:open").orElseThrow();
		assertEquals("tickets", open.getOwner());
		assertEquals("tickets.actions.open.label", ActionRegistry.label(open.qualified()).getKey());
		assertFalse(registry.find("open").isPresent());
	}

	@Test
	void forget_RemovesAStoppingPluginsActions() {
		scanner.scan(context("tickets", Actions.class));

		scanner.forget("tickets");

		assertTrue(registry.find("tickets:open").isEmpty());
	}

	@Test
	void scan_RefusesANameTakenAlready() {
		scanner.scan(context("tickets", Actions.class));

		assertThrows(IllegalStateException.class, () -> scanner.scan(context("tickets", Actions.class)));
	}

	@Test
	void scan_RefusesAMethodThatIsNotPublic() {
		assertThrows(IllegalStateException.class, () -> scanner.scan(context(null, Hidden.class)));
	}

	@Test
	void scan_RefusesAMethodOfAnotherShape() {
		assertThrows(IllegalStateException.class, () -> scanner.scan(context(null, Shapeless.class)));
	}

	@Test
	void scan_RefusesANameThatCannotNameTexts() {
		assertThrows(IllegalStateException.class, () -> scanner.scan(context(null, Misnamed.class)));
	}

	private static GenericApplicationContext context(String plugin, Class<?> bean) {
		GenericApplicationContext context = new GenericApplicationContext();
		if (plugin != null) {
			ExtensionContext extension = mock(ExtensionContext.class);
			ExtensionDescriptor descriptor = mock(ExtensionDescriptor.class);
			when(descriptor.getId()).thenReturn(plugin);
			when(extension.descriptor()).thenReturn(descriptor);
			context.registerBean(ExtensionContext.class, () -> extension);
		}
		context.registerBean(bean);
		context.refresh();

		return context;
	}

	public record Topic(String topic) {
	}

	public static class Actions {
		@Action("open")
		public void open(ActionContext context, Topic input) {
			// offered
		}

		@Action("ping")
		public void ping(ActionContext context) {
			// offered
		}
	}

	public static class Hidden {
		@Action("hidden")
		void hidden(ActionContext context) {
			// never offered
		}
	}

	public static class Shapeless {
		@Action("shapeless")
		public void shapeless(Topic input) {
			// never offered
		}
	}

	public static class Misnamed {
		@Action("Open")
		public void open(ActionContext context) {
			// never offered
		}
	}
}
