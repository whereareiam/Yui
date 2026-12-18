package me.whereareiam.yui.feeds.api.model;

import lombok.Builder;
import lombok.Getter;
import me.whereareiam.yui.feeds.api.type.Visibility;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Where an event happened: a repository, a Modrinth project, a news feed.
 */
@Getter
@Builder
public final class FeedProject {
	/**
	 * Its name, which {@code feeds:project} matches: {@code whereareiam/Yui} for a repository, a project's slug, a
	 * feed's name.
	 */
	private final @NotNull String name;
	/**
	 * Where it is, which a post links.
	 */
	private final @NotNull String url;
	private final @NotNull Visibility visibility;
	/**
	 * The branch it is developed on, such as {@code main}; a post names a pull request's base only when it is another.
	 * Null when the service has no branches or does not tell.
	 */
	private final @Nullable String defaultBranch;
	/**
	 * Its own site, such as a repository's website, which an announcement's download button links; null when it has
	 * none.
	 */
	private final @Nullable String homepage;
}
