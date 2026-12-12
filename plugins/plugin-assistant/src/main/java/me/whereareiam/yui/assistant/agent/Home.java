package me.whereareiam.yui.assistant.agent;

import lombok.Value;
import org.jetbrains.annotations.NotNull;

import java.nio.file.Path;
import java.time.ZoneId;

/**
 * Where the agents live: the plugin's folder, which holds {@code rules.md}, {@code personas/}, {@code notes/} and
 * {@code sandbox/}, and the server's time zone.
 */
@Value
public class Home {
	@NotNull Path folder;
	@NotNull ZoneId zone;
}
