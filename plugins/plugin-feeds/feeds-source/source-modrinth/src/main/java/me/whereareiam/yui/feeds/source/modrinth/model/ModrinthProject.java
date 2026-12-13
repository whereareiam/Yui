package me.whereareiam.yui.feeds.source.modrinth.model;

import lombok.Builder;
import lombok.Getter;
import lombok.extern.jackson.Jacksonized;
import org.jetbrains.annotations.Nullable;

/**
 * What Feeds reads of a project from Modrinth's {@code /v2/project/<id>}.
 */
@Getter
@Builder
@Jacksonized
public final class ModrinthProject {
	private final @Nullable String id;
	private final @Nullable String slug;
	private final @Nullable String title;
}
