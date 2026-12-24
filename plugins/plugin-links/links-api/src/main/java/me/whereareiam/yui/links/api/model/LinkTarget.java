package me.whereareiam.yui.links.api.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Value;
import me.whereareiam.yui.api.config.ConfigId;
import org.jetbrains.annotations.NotNull;

/**
 * Something members link an account of, such as a Minecraft network: the plugin that links it and the plugin's name for
 * it, written {@code <plugin id>:<name>} in files.
 *
 * <pre>{@code
 * LinkTarget.of("identica", "lantern").toString(); // identica:lantern
 * }</pre>
 */
@Value
public class LinkTarget {
	/**
	 * The id of the plugin that links it.
	 */
	@NotNull String plugin;

	/**
	 * The plugin's name for it.
	 */
	@NotNull String name;

	private LinkTarget(@NotNull String plugin, @NotNull String name) {
		this.plugin = ConfigId.of(plugin).toString();
		this.name = ConfigId.of(name).toString();
	}

	/**
	 * @param plugin the plugin's id
	 * @param name   its name for the target
	 * @return the target
	 * @throws IllegalArgumentException when one of them is not written as an id
	 */
	public static @NotNull LinkTarget of(@NotNull String plugin, @NotNull String name) {
		return new LinkTarget(plugin, name);
	}

	/**
	 * @param written the target as a file has it
	 * @return the target
	 * @throws IllegalArgumentException when it is not {@code <plugin id>:<name>}
	 */
	@JsonCreator(mode = JsonCreator.Mode.DELEGATING)
	public static @NotNull LinkTarget parse(@NotNull String written) {
		int colon = written.indexOf(':');
		if (colon < 0)
			throw new IllegalArgumentException("'" + written + "' names no plugin: write <plugin id>:<name>, such as identica:lantern");

		return new LinkTarget(written.substring(0, colon), written.substring(colon + 1));
	}

	@JsonValue
	@Override
	public @NotNull String toString() {
		return plugin + ":" + name;
	}
}
