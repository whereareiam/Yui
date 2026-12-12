package me.whereareiam.yui.common.config.provider;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.MissingNode;
import jakarta.annotation.PostConstruct;
import me.whereareiam.configura.Configura;
import me.whereareiam.yui.api.Registry;
import me.whereareiam.yui.api.Reloadable;
import me.whereareiam.yui.api.config.ConfigProvider;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Base of Yui's own configuration providers: registers each for reloads and reads its file through Yui's
 * Configura instance, never writing it.
 *
 * <p>Files are in the data folder unless a provider names another (styles use their own folder).</p>
 */
public abstract class DefaultConfigProvider<T> extends ConfigProvider<T> {
	@Autowired
	@Qualifier("dataPath")
	private Path dataPath;

	@Autowired
	private Registry<Reloadable> reloadables;

	@Autowired
	private Configura configura;

	@PostConstruct
	private void register() {
		reloadables.register(this);
	}

	/**
	 * The folder this provider's file is in: the data folder, unless a provider keeps its file elsewhere.
	 *
	 * @return the folder the file is read from
	 */
	protected @NotNull Path folder() {
		return dataPath;
	}

	/**
	 * Reads a file in {@link #folder()} and fills in what it lacks from the defaults. The file is never written:
	 * it may be read-only, and a missing file means every setting takes its default.
	 *
	 * @param name     the file's name without extension, such as {@code settings}
	 * @param defaults the values a missing setting takes
	 * @return the file's content, completed by the defaults
	 */
	protected @NotNull T read(@NotNull String name, @NotNull T defaults) {
		return configura.merge(folder().resolve(name).toString(), defaults);
	}

	/**
	 * Reads a file in {@link #folder()} as a tree, to look at it before choosing how to bind it.
	 *
	 * @param name the file's name without extension
	 * @return the file's content, or a missing node when there is no such file
	 */
	protected @NotNull JsonNode readNode(@NotNull String name) {
		Path file = folder().resolve(name + configura.extension());
		if (!Files.exists(file)) return MissingNode.getInstance();

		return configura.readNode(file);
	}

	/**
	 * Reads any file as a tree, such as one of a folder of the provider's.
	 *
	 * @param file the file
	 * @return its content
	 */
	protected @NotNull JsonNode readNode(@NotNull Path file) {
		return configura.readNode(file);
	}

	/**
	 * @return the extension of configuration files, with its dot, such as {@code .yml}
	 */
	protected @NotNull String extension() {
		return configura.extension();
	}
}
