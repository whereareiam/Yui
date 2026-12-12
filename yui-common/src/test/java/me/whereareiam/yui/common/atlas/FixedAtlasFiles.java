package me.whereareiam.yui.common.atlas;

import org.jetbrains.annotations.NotNull;

/**
 * An {@link AtlasProvider} that gives fixed names, without files.
 */
final class FixedAtlasFiles extends AtlasProvider {
	private final @NotNull AtlasIndex index;

	FixedAtlasFiles(@NotNull AtlasIndex index) {
		this.index = index;
	}

	@Override
	protected @NotNull AtlasIndex load() {
		return index;
	}
}
