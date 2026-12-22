package me.whereareiam.yui.common.config.provider;

import com.fasterxml.jackson.databind.JsonNode;
import me.whereareiam.configura.Configura;
import me.whereareiam.yui.api.config.ConfigPath;
import me.whereareiam.yui.api.config.ConfigProvider;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Base of Yui's own configuration providers: reads its file through Yui's Configura instance, the server's own over the
 * shared one, never writing either, and again on each reload.
 *
 * <p>Files are in the configuration folder unless a provider names another (styles use their own folder).</p>
 */
public abstract class DefaultConfigProvider<T> extends ConfigProvider<T> {
	@Autowired
	private ConfigPath files;
	@Autowired
	private Configura configura;

	/**
	 * The folder this provider's file is in: the configuration folder, unless a provider keeps its file elsewhere.
	 *
	 * @return the folder the file is read from
	 */
	protected @NotNull ConfigPath folder() {
		return files;
	}

	/**
	 * Reads a file in {@link #folder()} and fills in what it lacks from the defaults. The file is never written:
	 * it may be read-only, and a missing file means every setting takes its default.
	 *
	 * @param name     the file's path inside the folder, without extension, such as {@code settings}
	 * @param defaults the values a missing setting takes
	 * @return the file's content, completed by the defaults
	 */
	protected @NotNull T read(@NotNull String name, @NotNull T defaults) {
		return configura.merge(folder().resolve(name).getLayers(), defaults);
	}

	/**
	 * Reads a file in {@link #folder()} as a tree, to look at it before choosing how to bind it.
	 *
	 * @param name the file's path inside the folder, without extension
	 * @return the file's content, empty when there is no such file
	 */
	protected @NotNull JsonNode readNode(@NotNull String name) {
		return configura.readNode(folder().resolve(name).getLayers());
	}

	/**
	 * @return the extension of configuration files, with its dot, such as {@code .yml}
	 */
	protected @NotNull String extension() {
		return configura.extension();
	}
}
