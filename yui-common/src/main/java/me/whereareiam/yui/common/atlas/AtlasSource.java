package me.whereareiam.yui.common.atlas;

import me.whereareiam.yui.api.atlas.AtlasKind;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Names Atlas has besides its files, such as the categories and channels of {@code channels/}. A source's names come
 * before the files'. A name may be known before it has ids, such as a channel Yui is about to make.
 */
public interface AtlasSource {
	/**
	 * @param kind a kind
	 * @param name a name
	 * @return the name's ids of the kind, possibly none yet; empty when the source does not have the name of that kind
	 */
	@NotNull Optional<Set<Long>> ids(@NotNull AtlasKind kind, @NotNull String name);

	/**
	 * @param kind a kind
	 * @return every name of the kind, with its ids
	 */
	@NotNull Map<String, Set<Long>> names(@NotNull AtlasKind kind);
}
