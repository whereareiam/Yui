package me.whereareiam.yui.gradle;

import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.Optional;
import org.gradle.api.tasks.OutputDirectory;
import org.gradle.api.tasks.TaskAction;
import org.gradle.work.DisableCachingByDefault;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

/**
 * Writes {@code yui-plugin.yml}, the descriptor Yui reads from a plugin's jar.
 */
@DisableCachingByDefault(because = "It writes one small file from its inputs, as fast as the build cache would restore it")
public abstract class WriteDescriptor extends DefaultTask {
	@Input
	public abstract Property<String> getId();

	@Input
	public abstract Property<String> getVersion();

	@Input
	public abstract Property<String> getMain();

	@Input
	public abstract ListProperty<String> getDependencies();

	@Input
	public abstract ListProperty<String> getOptionalDependencies();

	@Input
	public abstract ListProperty<String> getExports();

	@Input
	@Optional
	public abstract Property<String> getUpdates();

	@OutputDirectory
	public abstract DirectoryProperty getOutput();

	@TaskAction
	public void write() throws IOException {
		if (!getId().isPresent() || !getMain().isPresent())
			throw new GradleException("yuiPlugin { } needs an id and a main class");

		StringBuilder yaml = new StringBuilder()
				.append("id: ").append(getId().get()).append('\n')
				.append("version: ").append(quoted(semantic(getVersion().get()))).append('\n')
				.append("main: ").append(getMain().get()).append('\n');
		list(yaml, "dependencies", dependencies());
		list(yaml, "exports", getExports().get());
		updates(yaml);

		Path file = getOutput().get().getAsFile().toPath().resolve("yui-plugin.yml");
		Files.createDirectories(file.getParent());
		Files.writeString(file, yaml);
	}

	// The plugins it needs, then those it uses when they are installed; a plugin is one or the other.
	private List<String> dependencies() {
		List<String> optional = getOptionalDependencies().get();
		List<String> both = getDependencies().get().stream().filter(optional::contains).toList();
		if (!both.isEmpty())
			throw new GradleException("yuiPlugin lists " + String.join(", ", both) + " in both dependencies and optionalDependencies");

		return Stream.concat(getDependencies().get().stream().map(id -> "id: " + id),
				optional.stream().map(id -> "{ id: " + id + ", optional: true }")).toList();
	}

	private void updates(StringBuilder yaml) {
		if (!getUpdates().isPresent() || getUpdates().get().isBlank()) return;

		String[] where = getUpdates().get().split(":", 2);
		if (where.length != 2) throw new GradleException("yuiPlugin.updates is <provider>:<id>, such as GITHUB:whereareiam/Yui");

		yaml.append("updater:\n  release: { provider: ").append(where[0]).append(", id: ").append(where[1]).append(" }\n");
	}

	private static void list(StringBuilder yaml, String key, List<String> entries) {
		if (entries.isEmpty()) return;

		yaml.append(key).append(":\n");
		entries.forEach(entry -> yaml.append("  - ").append(entry).append('\n'));
	}

	// Chassis reads semantic versions only, so a version that is none stops the build here, not Yui at startup.
	private static String semantic(String version) {
		if (!version.matches("\\d+\\.\\d+\\.\\d+([-+].*)?"))
			throw new GradleException("A plugin's version is a semantic version, such as 1.2.0 or 1.2.1-dev.3+a92e014; " + version + " is none");

		return version;
	}

	private static String quoted(String text) {
		return "\"" + text.replace("\"", "\\\"") + "\"";
	}
}
