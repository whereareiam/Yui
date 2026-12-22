package me.whereareiam.yui.adapter.plugin;

import lombok.RequiredArgsConstructor;
import me.whereareiam.chassis.ExtensionFactory;
import me.whereareiam.chassis.adapter.attache.AttacheLibraries;
import me.whereareiam.chassis.common.ChassisHost;
import me.whereareiam.chassis.exception.ExtensionException;
import me.whereareiam.yui.api.plugin.YuiPlugin;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.nio.file.Path;

/**
 * The libraries Yui's plugins declare: where Attache keeps them and where they come from. {@link PluginHost} loads a
 * plugin's libraries with it as the plugin starts, and {@link #fetch} downloads those of every plugin without
 * starting any, such as while an image of Yui is built, so that the first start needs no repository. The fetch
 * prepares each plugin on the class loader its start gives it, so it downloads exactly what the start needs.
 */
@RequiredArgsConstructor
public final class PluginLibraries {
	static final String DESCRIPTOR = "yui-plugin.yml";

	private final @NotNull Path data;

	/**
	 * Downloads the libraries of every plugin jar of a folder into Yui's data folder.
	 *
	 * @param plugins the folder of plugin jars
	 * @throws IOException           when the folder cannot be read
	 * @throws IllegalStateException when a jar cannot be read as a plugin, its dependencies are missing, or a library of
	 *                               it cannot be downloaded; unchecked, as the launcher that calls it runs before
	 *                               Chassis' classes are loaded and must name none of them
	 */
	public void fetch(@NotNull Path plugins) throws IOException {
		try {
			new ChassisHost<>(PluginHost.options(plugins, data).build(), YuiPlugin.class, base -> base, ExtensionFactory.CONSTRUCTOR)
					.prepare();
		} catch (ExtensionException failure) {
			throw new IllegalStateException("The plugins' libraries cannot be downloaded: " + failure.getMessage(), failure);
		}
	}

	AttacheLibraries preparation() {
		return AttacheLibraries.builder()
				.folder(data.resolve("libraries"))
				.repository("https://registry.whereareiam.me/maven/packages")
				.build();
	}
}
