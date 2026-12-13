package me.whereareiam.yui.feeds.source.modrinth.model;

import lombok.Builder;
import lombok.Getter;
import lombok.extern.jackson.Jacksonized;
import me.whereareiam.yui.feeds.source.modrinth.type.ModrinthVersionType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * What Feeds reads of a version from Modrinth's {@code /v2/project/<id>/version}, newest first.
 */
@Getter
@Builder
@Jacksonized
public final class ModrinthVersion {
	private final @Nullable String id;
	private final @Nullable String name;
	private final @Nullable String versionNumber;
	@Builder.Default
	private final @NotNull ModrinthVersionType versionType = ModrinthVersionType.OTHER;
	private final @Nullable String changelog;
}
