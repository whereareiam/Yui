package me.whereareiam.yui.installation.api;

import org.jetbrains.annotations.NotNull;

import java.util.Map;

/**
 * Tells which file each setting of a server comes from: the one every server shares, or the server's own over it.
 */
public interface SettingOrigins {
	/**
	 * @param file a file of the configuration folder, as a path inside it with {@code /} and without extension, such as
	 *             {@code settings} or {@code plugins/feeds/feeds}
	 * @return the file each setting comes from, as a path inside Yui's folder, by the setting's path with dots; settings
	 * no file names, which take their defaults, are left out
	 * @throws IllegalArgumentException when it is no path of a file inside the folder
	 */
	@NotNull Map<String, String> of(@NotNull String file);
}
