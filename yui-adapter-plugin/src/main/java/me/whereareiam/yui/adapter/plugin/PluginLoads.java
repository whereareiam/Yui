package me.whereareiam.yui.adapter.plugin;

import lombok.Getter;
import me.whereareiam.chassis.common.loading.SharedLoads;
import org.jetbrains.annotations.NotNull;

/**
 * The plugins' jars as loaded for every server: each server runs its own instances of its plugins, and a plugin that
 * several of them run is in memory once.
 */
@Getter
public final class PluginLoads {
	private final @NotNull SharedLoads loads = new SharedLoads();
}
