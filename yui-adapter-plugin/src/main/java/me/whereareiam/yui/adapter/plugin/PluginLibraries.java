package me.whereareiam.yui.adapter.plugin;

import lombok.RequiredArgsConstructor;
import me.whereareiam.chassis.ExtensionPreparation;
import me.whereareiam.chassis.adapter.attache.AttacheLibraries;
import me.whereareiam.chassis.common.discovery.ExtensionDiscovery;
import me.whereareiam.chassis.model.ExtensionDescriptor;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;

/**
 * The libraries Yui's plugins declare: where Attache keeps them and where they come from. {@link PluginHost} loads a
 * plugin's libraries with it as the plugin starts, and {@link #fetch} downloads those of every plugin without
 * starting any, such as while an image of Yui is built, so that the first start needs no repository.
 */
@RequiredArgsConstructor
public final class PluginLibraries {
	static final String DESCRIPTOR = "yui-plugin.yml";

	private final @NotNull Path data;

	/**
	 * Downloads the libraries of every plugin jar of a folder into Yui's data folder.
	 *
	 * @param plugins the folder of plugin jars
	 * @throws IOException           when the folder or a jar cannot be read
	 * @throws IllegalStateException when a jar cannot be read as a plugin, or a library of it cannot be downloaded
	 */
	public void fetch(@NotNull Path plugins) throws IOException {
		AttacheLibraries libraries = preparation();

		for (ExtensionDiscovery.Found<Void> plugin : new ExtensionDiscovery<Void>(plugins, DESCRIPTOR).discover()) {
			if (plugin.descriptor() == null)
				throw new IllegalStateException(plugin.jar().getFileName() + " cannot be read as a plugin of Yui", plugin.failure());

			fetch(libraries, plugin.jar(), plugin.descriptor());
		}
	}

	AttacheLibraries preparation() {
		return AttacheLibraries.builder()
				.folder(data.resolve("libraries"))
				.repository("https://registry.whereareiam.me/maven/packages")
				.build();
	}

	private void fetch(AttacheLibraries libraries, Path jar, ExtensionDescriptor descriptor) throws IOException {
		try (URLClassLoader loader = new URLClassLoader(new URL[]{jar.toUri().toURL()}, PluginLibraries.class.getClassLoader())) {
			libraries.prepare(new Unstarted(descriptor, jar, loader)).close();
		} catch (IOException e) {
			throw e;
		} catch (Exception e) {
			throw new IllegalStateException("The libraries of the plugin '" + descriptor.getId() + "' cannot be downloaded", e);
		}
	}

	// A plugin that is not started: its libraries are downloaded, and none is added to a class loader.
	private record Unstarted(
			@NotNull ExtensionDescriptor descriptor,
			@NotNull Path jar,
			@NotNull ClassLoader classLoader
	) implements ExtensionPreparation.Loader {
		@Override
		public void addJar(@NotNull Path library) {
		}
	}
}
