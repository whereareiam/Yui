package me.whereareiam.yui.api.type;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * The format Yui's configuration files are written in, with the extension a file of it has. Yui reads it once, at
 * start, through {@link me.whereareiam.yui.api.config.ConfigurationTypeResolver}, and every file is read in it.
 */
@Getter
@RequiredArgsConstructor
public enum ConfigurationType {
	/**
	 * YAML configuration format with .yml extension
	 */
	YAML(".yml"),

	/**
	 * JSON configuration format with .json extension
	 */
	JSON(".json");

	private final String extension;
}
