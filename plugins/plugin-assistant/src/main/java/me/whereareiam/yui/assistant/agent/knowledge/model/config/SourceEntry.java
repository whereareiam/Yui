package me.whereareiam.yui.assistant.agent.knowledge.model.config;

import lombok.Getter;
import lombok.Setter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * One source of an agent's knowledge: a git repository ({@code git} and {@code ref}) or a folder of the plugin's
 * ({@code files}, relative to {@code plugins/assistant/}), and the files of it the agent keeps. A source names one of
 * the two.
 */
@Getter
@Setter
public class SourceEntry {
	/**
	 * The source's folder in the sandbox.
	 */
	private @NotNull String name = "";

	private @Nullable String git;
	private @NotNull String ref = "main";

	/**
	 * A token for a private repository, written as a reference to an environment variable.
	 */
	private @Nullable String token;

	private @Nullable String files;

	/**
	 * Glob patterns of the files to keep, relative to the source; every file when empty.
	 */
	private @NotNull List<String> include = new ArrayList<>();
}
