package me.whereareiam.yui.feeds.source.modrinth.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Builder;
import lombok.Getter;
import lombok.Singular;
import lombok.extern.jackson.Jacksonized;
import me.whereareiam.yui.feeds.source.modrinth.type.ModrinthVersionType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * What Feeds reads of a version from Modrinth's {@code /v2/project/<id>/version}, newest first.
 */
@Getter
@Builder(toBuilder = true)
@Jacksonized
public final class ModrinthVersion {
	private final @Nullable String id;
	private final @Nullable String name;
	private final @Nullable String versionNumber;
	@Builder.Default
	private final @NotNull ModrinthVersionType versionType = ModrinthVersionType.OTHER;
	private final @Nullable String changelog;
	/**
	 * Everything Modrinth told of the version, by dotted path, as {@link ModrinthApi} reads it beside the rest.
	 */
	@JsonIgnore
	@Singular
	private final @NotNull Map<String, String> details;
}
