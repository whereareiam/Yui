package me.whereareiam.yui.adapter.command;

import me.whereareiam.chassis.ExtensionContext;
import me.whereareiam.chassis.model.ExtensionDescriptor;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.GenericApplicationContext;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DefinitionNamespaceTest {
	@Test
	void aPluginsContext_QualifiesIdsWithThePluginsId() {
		ExtensionContext extension = mock(ExtensionContext.class);
		ExtensionDescriptor descriptor = mock(ExtensionDescriptor.class);
		when(descriptor.getId()).thenReturn("onboarding");
		when(extension.descriptor()).thenReturn(descriptor);

		GenericApplicationContext yui = context(null);
		GenericApplicationContext plugin = context(extension);
		plugin.setParent(yui);

		DefinitionNamespace namespace = DefinitionNamespace.of(plugin);

		assertEquals("onboarding:verify", namespace.qualify("verify"));
		assertEquals("verify", namespace.unqualify("onboarding:verify"));
	}

	@Test
	void yuisOwnContext_LeavesIdsAsTheyAre() {
		DefinitionNamespace namespace = DefinitionNamespace.of(context(null));

		assertNull(namespace.getPluginId());
		assertEquals("verify", namespace.qualify("verify"));
	}

	private static GenericApplicationContext context(ExtensionContext extension) {
		GenericApplicationContext context = new GenericApplicationContext();
		if (extension != null) context.getBeanFactory().registerSingleton("extension", extension);
		context.refresh();

		return context;
	}
}
