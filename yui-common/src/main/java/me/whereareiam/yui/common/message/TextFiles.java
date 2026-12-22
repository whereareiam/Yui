package me.whereareiam.yui.common.message;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.semantica.catalog.Layer;
import me.whereareiam.semantica.source.file.FileSource;
import me.whereareiam.yui.api.config.ConfigPath;
import org.jetbrains.annotations.NotNull;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * The layers a {@code messages/} folder gives over the defaults of the jars: the texts every server shares, and the
 * server's own over them.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class TextFiles {
	static @NotNull List<Layer> layers(@NotNull ConfigPath folder) {
		List<Layer> layers = new ArrayList<>();
		for (Path files : folder.getLayers())
			layers.add(Layer.of(FileSource.of(files, MessageConfiguration.TEXTS), priority(folder, files)));

		return layers;
	}

	/**
	 * @param owner  the plugin the texts belong to, whose id their keys start with
	 * @param folder the plugin's {@code messages/} folder
	 * @return its layers, which go when the plugin's are removed
	 */
	static @NotNull List<Layer> layers(@NotNull String owner, @NotNull ConfigPath folder) {
		List<Layer> layers = new ArrayList<>();
		for (Path files : folder.getLayers()) {
			FileSource source = FileSource.builder(files, MessageConfiguration.TEXTS).prefix(owner).build();
			layers.add(Layer.owned(owner, source, priority(folder, files)));
		}

		return layers;
	}

	// The server's own folder is the last one.
	private static int priority(ConfigPath folder, Path files) {
		return files.equals(folder.getLayers().getLast()) ? Layer.OVERRIDES : Layer.SHARED;
	}
}
