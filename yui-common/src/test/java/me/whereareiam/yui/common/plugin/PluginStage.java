package me.whereareiam.yui.common.plugin;

import me.whereareiam.chassis.ExtensionContext;
import me.whereareiam.chassis.model.ExtensionDescriptor;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.support.GenericApplicationContext;

import java.util.ArrayList;
import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Plugin contexts for the tests of plugin parts, kept in {@link PluginContexts} as {@link DefaultPluginRegistrations}
 * keeps them. A dependent's context receives beans of its dependency the way Chassis hands them down: the same objects,
 * registered under the dependency's id.
 */
public final class PluginStage implements AutoCloseable {
	private final PluginContexts contexts = new PluginContexts();
	private final List<GenericApplicationContext> made = new ArrayList<>();

	/**
	 * @return the running plugins' contexts, for the parts under test
	 */
	public @NotNull PluginContexts contexts() {
		return contexts;
	}

	/**
	 * Makes a plugin's context, not refreshed yet, which {@link #close()} closes.
	 *
	 * @return the context
	 */
	public @NotNull GenericApplicationContext context() {
		GenericApplicationContext context = new GenericApplicationContext();
		made.add(context);

		return context;
	}

	/**
	 * Hands a dependency's bean down into a dependent's context, as Chassis does with an exported one.
	 *
	 * @param dependent  the dependent's context, not refreshed yet
	 * @param dependency the dependency's context
	 * @param name       the bean's name in the dependency's context
	 */
	public void handDown(
			@NotNull GenericApplicationContext dependent,
			@NotNull GenericApplicationContext dependency,
			@NotNull String name
	) {
		dependent.getBeanFactory().registerSingleton("chassis." + dependency.getId() + "." + name, dependency.getBean(name));
	}

	/**
	 * Keeps a plugin's context as running, as it attaches.
	 *
	 * @param id           the plugin's id
	 * @param plugin       its refreshed context
	 * @param dependencies the ids of the plugins it depends on
	 * @return its context of this load, for the parts' {@code attach}
	 */
	public @NotNull ExtensionContext start(@NotNull String id, @NotNull GenericApplicationContext plugin, String... dependencies) {
		contexts.add(id, plugin);

		return extension(id, dependencies);
	}

	/**
	 * @param id           a plugin's id
	 * @param dependencies the ids of the plugins it depends on
	 * @return the plugin's context of this load, naming its id and dependencies
	 */
	public static @NotNull ExtensionContext extension(@NotNull String id, String... dependencies) {
		ExtensionDescriptor descriptor = mock(ExtensionDescriptor.class);
		when(descriptor.getId()).thenReturn(id);
		List<ExtensionDescriptor.Dependency> needed = new ArrayList<>();
		for (String dependency : dependencies) needed.add(ExtensionDescriptor.Dependency.builder().id(dependency).build());
		when(descriptor.getDependencies()).thenReturn(needed);

		ExtensionContext extension = mock(ExtensionContext.class);
		when(extension.descriptor()).thenReturn(descriptor);

		return extension;
	}

	@Override
	public void close() {
		made.forEach(GenericApplicationContext::close);
	}
}
