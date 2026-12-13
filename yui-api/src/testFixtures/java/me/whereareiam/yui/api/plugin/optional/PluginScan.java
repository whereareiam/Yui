package me.whereareiam.yui.api.plugin.optional;

import me.whereareiam.chassis.model.ExtensionDescriptor;
import me.whereareiam.chassis.model.Version;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.context.annotation.ClassPathBeanDefinitionScanner;
import org.springframework.core.io.DefaultResourceLoader;

import java.util.Arrays;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Scans a plugin's package as its context's scan does, with the given plugins running, for the tests of beans that
 * exist only {@link WithPlugin with a plugin}: which beans it finds, and which classes it loaded on the way.
 *
 * <pre>{@code
 * PluginScan scan = PluginScan.of("me.whereareiam.yui.tickets.command", "tickets", Set.of("assistant"), Set.of());
 * assertFalse(scan.beans().contains(OpenTool.class.getName()));
 * }</pre>
 */
public final class PluginScan {
	private final Set<String> beans;
	private final Set<String> loaded;

	private PluginScan(Set<String> beans, Set<String> loaded) {
		this.beans = beans;
		this.loaded = loaded;
	}

	/**
	 * @param base     the package to scan, with its subpackages
	 * @param id       the plugin's id
	 * @param optional the ids of the plugins it lists under {@code optionalDependencies}
	 * @param running  the ids of the plugins that run
	 * @return what the scan found and loaded
	 */
	public static @NotNull PluginScan of(@NotNull String base, @NotNull String id, @NotNull Set<String> optional,
			@NotNull Set<String> running) {
		ExtensionDescriptor.ExtensionDescriptorBuilder descriptor = ExtensionDescriptor.builder()
				.id(id).name(id).version(Version.parse("1.0.0")).main(base + ".Main");
		optional.forEach(dependency -> descriptor.dependency(
				ExtensionDescriptor.Dependency.builder().id(dependency).optional(true).build()));

		DefaultListableBeanFactory yui = new DefaultListableBeanFactory();
		yui.registerSingleton("plugins", new RunningPlugins(running));
		DefaultListableBeanFactory plugin = new DefaultListableBeanFactory(yui);
		plugin.registerSingleton("descriptor", descriptor.build());

		Recording loader = new Recording(PluginScan.class.getClassLoader());
		ClassPathBeanDefinitionScanner scanner = new ClassPathBeanDefinitionScanner(plugin, true);
		scanner.setResourceLoader(new DefaultResourceLoader(loader));
		scanner.scan(base);

		Set<String> beans = Arrays.stream(plugin.getBeanDefinitionNames())
				.map(name -> plugin.getBeanDefinition(name).getBeanClassName())
				.filter(Objects::nonNull)
				.collect(Collectors.toUnmodifiableSet());

		return new PluginScan(beans, Set.copyOf(loader.loaded));
	}

	/**
	 * @return the full names of the classes of the beans found
	 */
	public @NotNull Set<String> beans() {
		return beans;
	}

	/**
	 * @return the full names of the classes the scan loaded
	 */
	public @NotNull Set<String> loaded() {
		return loaded;
	}

	// Notes each class asked of it, and has its parent load it.
	private static final class Recording extends ClassLoader {
		private final Set<String> loaded = ConcurrentHashMap.newKeySet();

		private Recording(ClassLoader parent) {
			super(parent);
		}

		@Override
		protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
			loaded.add(name);

			return super.loadClass(name, resolve);
		}
	}
}
