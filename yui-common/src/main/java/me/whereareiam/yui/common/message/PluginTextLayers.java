package me.whereareiam.yui.common.message;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import me.whereareiam.semantica.catalog.Layer;
import me.whereareiam.semantica.common.Semantica;
import me.whereareiam.semantica.source.file.ClasspathSource;
import me.whereareiam.semantica.source.file.FileSource;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Service;

import java.nio.file.Path;

/**
 * A plugin's texts, owned by it: the defaults its jar carries for the messages it declares, under
 * {@code plugins/<id>/messages/<locale>/}, whose keys start with its id. They go when the plugin stops.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PluginTextLayers {
	private final @NotNull Semantica semantica;

	/**
	 * @param owner  the plugin's id
	 * @param anchor a class of the plugin's jar, such as its main class
	 * @param folder the plugin's {@code messages/} folder
	 */
	public void add(@NotNull String owner, @NotNull Class<?> anchor, @NotNull Path folder) {
		semantica.replace(owner,
				Layer.owned(owner, ClasspathSource.of(anchor, MessageConfiguration.TEXTS), Layer.DEFAULTS),
				Layer.owned(owner, FileSource.builder(folder, MessageConfiguration.TEXTS).prefix(owner).build(), Layer.OVERRIDES));
		log.info("[Messages] Loaded the texts of {}", owner);
	}

	public void remove(@NotNull String owner) {
		semantica.remove(owner);
	}
}
