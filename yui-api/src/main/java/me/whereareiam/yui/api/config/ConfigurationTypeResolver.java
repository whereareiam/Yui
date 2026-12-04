package me.whereareiam.yui.api.config;

import me.whereareiam.yui.api.type.ConfigurationType;
import org.jetbrains.annotations.NotNull;

/**
 * Tells which format Yui's configuration files are written in. Yui asks it once, when it builds the reader of its
 * files, so every file is read in the same format.
 */
public interface ConfigurationTypeResolver {
	@NotNull ConfigurationType getConfigurationType();
}
