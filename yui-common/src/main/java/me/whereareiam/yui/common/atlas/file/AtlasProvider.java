package me.whereareiam.yui.common.atlas.file;

import me.whereareiam.yui.common.config.provider.DefaultConfigProvider;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

/**
 * Reads every file under {@code atlas/}, in any folders. Each file holds names; each name says what it is per kind, as
 * one id or a list of ids. A name written in two files, a name that is no key, or a value that is no id stops Yui,
 * naming the file. Without the folder Atlas has no names, and settings write ids.
 *
 * <pre>{@code
 * socialismus:
 *   role: "1206953855913300041"
 *   category: "1389597327718875196"
 *   channels: ["1368882378465873990", "1389597515124441168"]
 * }</pre>
 */
@Component
public class AtlasProvider extends DefaultConfigProvider<AtlasIndex> {
	@Override
	protected @NotNull AtlasIndex load() {
		return AtlasFiles.read(folder().resolve("atlas"), this::readNode, extension());
	}

	@Override
	public Class<AtlasIndex> getObjectType() {
		return AtlasIndex.class;
	}
}
