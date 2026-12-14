package me.whereareiam.yui.feeds.source.model;

import lombok.Builder;
import lombok.Getter;
import lombok.extern.jackson.Jacksonized;
import org.jetbrains.annotations.Nullable;

/**
 * A release as GitHub and Forgejo list a repository's releases: its tag, and whether it is a draft or a pre-release.
 */
@Getter
@Builder
@Jacksonized
public final class ListedRelease {
	private final @Nullable String tagName;
	private final boolean draft;
	private final boolean prerelease;
}
