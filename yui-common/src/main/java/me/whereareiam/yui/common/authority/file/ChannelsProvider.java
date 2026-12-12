package me.whereareiam.yui.common.authority.file;

import me.whereareiam.yui.api.model.config.channels.Channels;
import me.whereareiam.yui.common.config.provider.DefaultConfigProvider;
import org.jetbrains.annotations.NotNull;
import org.springframework.context.annotation.DependsOn;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

/**
 * Reads every file under {@code channels/}, in any folders, into one layout. Without the folder Yui keeps no channel.
 */
@Component
@DependsOn("atlasProvider")
public class ChannelsProvider extends DefaultConfigProvider<Channels> {
	@Override
	protected @NotNull Channels load() {
		Path root = folder().resolve("channels");
		if (!Files.isDirectory(root)) return new Channels();

		ChannelFiles files = new ChannelFiles();
		for (Path file : files(root)) files.add(root.relativize(file).toString().replace('\\', '/'), read(file));

		return files.merged();
	}

	@Override
	public Class<Channels> getObjectType() {
		return Channels.class;
	}

	private Channels read(Path file) {
		String name = file.toString();

		return read(name.substring(0, name.length() - extension().length()), new Channels());
	}

	private List<Path> files(Path root) {
		try (Stream<Path> walk = Files.walk(root)) {
			return walk.filter(Files::isRegularFile)
					.filter(path -> path.getFileName().toString().endsWith(extension()))
					.sorted()
					.toList();
		} catch (IOException exception) {
			throw new UncheckedIOException("channels/ cannot be read", exception);
		}
	}
}
