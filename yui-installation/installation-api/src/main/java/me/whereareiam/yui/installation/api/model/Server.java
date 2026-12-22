package me.whereareiam.yui.installation.api.model;

import lombok.Builder;
import lombok.Getter;
import me.whereareiam.yui.api.config.ConfigPath;
import org.jetbrains.annotations.NotNull;

import java.nio.file.Path;

/**
 * The Discord server a context of Yui serves. Yui runs one context for each server it is in, with that server's own
 * files, texts, panels, plugins and data; everything in it is about this server alone.
 */
@Getter
@Builder
public final class Server {
	private final long id;
	/**
	 * The name {@code settings.yml} gives the server, or its id when it names none.
	 */
	private final @NotNull String name;
	/**
	 * Whether it is the host's own server, whose staff also look after the installation itself.
	 */
	private final boolean host;
	/**
	 * Where its configuration lies: the files every server shares, and its own over them.
	 */
	private final @NotNull ConfigPath files;
	/**
	 * The folder in which Yui keeps what is this server's alone: which of the plugins are off, and what they write.
	 */
	private final @NotNull Path data;
}
