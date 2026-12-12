package me.whereareiam.yui.common.atlas;

import me.whereareiam.yui.common.atlas.file.AtlasIndex;
import me.whereareiam.yui.common.atlas.file.AtlasProvider;
import org.jetbrains.annotations.NotNull;

/**
 * An {@link AtlasProvider} that gives fixed names, without files.
 */
public final class FixedAtlasFiles extends AtlasProvider {
	private final @NotNull AtlasIndex index;

	public FixedAtlasFiles(@NotNull AtlasIndex index) {
		this.index = index;
	}

	@Override
	protected @NotNull AtlasIndex load() {
		return index;
	}
}
