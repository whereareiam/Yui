package me.whereareiam.yui.api.plugin.optional;

import me.whereareiam.chassis.model.ExtensionDescriptor;
import me.whereareiam.chassis.model.Version;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.core.type.AnnotationMetadata;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * A bean {@link WithPlugin with a plugin} exists while that plugin runs, and a plugin that does not depend on it is
 * refused.
 */
class WithPluginConditionTest {
	private final WithPluginCondition condition = new WithPluginCondition();

	@Test
	void theBean_ExistsWhileTheOptionalPluginRuns() {
		assertTrue(condition.matches(context(Set.of("assistant"), true), AnnotationMetadata.introspect(Tool.class)));
		assertFalse(condition.matches(context(Set.of(), true), AnnotationMetadata.introspect(Tool.class)));
	}

	@Test
	void aPluginThatDoesNotDependOnIt_IsRefused() {
		assertThrows(IllegalStateException.class,
				() -> condition.matches(context(Set.of("assistant"), false), AnnotationMetadata.introspect(Tool.class)));
	}

	private static ConditionContext context(Set<String> running, boolean depends) {
		DefaultListableBeanFactory yui = new DefaultListableBeanFactory();
		yui.registerSingleton("plugins", new RunningPlugins(running));
		DefaultListableBeanFactory plugin = new DefaultListableBeanFactory(yui);
		ExtensionDescriptor.ExtensionDescriptorBuilder descriptor = ExtensionDescriptor.builder()
				.id("tickets").name("tickets").version(Version.parse("1.0.0")).main("org.example.Tickets");
		if (depends) descriptor.dependency(ExtensionDescriptor.Dependency.builder().id("assistant").optional(true).build());
		plugin.registerSingleton("descriptor", descriptor.build());

		ConditionContext context = mock(ConditionContext.class);
		when(context.getBeanFactory()).thenReturn(plugin);

		return context;
	}

	@WithPlugin("assistant")
	private static final class Tool {
	}
}
