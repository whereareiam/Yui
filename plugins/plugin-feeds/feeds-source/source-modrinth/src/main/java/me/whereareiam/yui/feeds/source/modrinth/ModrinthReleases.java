package me.whereareiam.yui.feeds.source.modrinth;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import me.whereareiam.yui.feeds.api.model.FeedProject;
import me.whereareiam.yui.feeds.api.type.EventAction;
import me.whereareiam.yui.feeds.api.type.EventKind;
import me.whereareiam.yui.feeds.api.type.Visibility;
import me.whereareiam.yui.feeds.source.modrinth.model.ModrinthProject;
import me.whereareiam.yui.feeds.source.modrinth.model.ModrinthVersion;
import me.whereareiam.yui.feeds.source.modrinth.type.ModrinthVersionType;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Turns a new version of a Modrinth project into Feeds' release: published for a {@code release}, pre-released for a
 * {@code beta} or {@code alpha}. Every project Modrinth answers without a token is public.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class ModrinthReleases {
	/**
	 * The name {@code feeds:source} matches.
	 */
	static final String SOURCE = "modrinth";

	private static final String SITE = "https://modrinth.com/project/";

	/**
	 * @param project the project, which {@code feeds:project} matches by its slug
	 * @param version its new version
	 * @return the release
	 */
	static @NotNull FeedEvent of(@NotNull ModrinthProject project, @NotNull ModrinthVersion version) {
		String slug = Objects.requireNonNullElse(project.getSlug(), Objects.requireNonNullElse(project.getId(), "?"));
		String number = version.getVersionNumber();
		String name = version.getName();
		boolean named = name != null && !name.isBlank() && !name.equals(number);

		return FeedEvent.builder()
				.source(SOURCE)
				.kind(EventKind.RELEASE)
				.action(version.getVersionType() == ModrinthVersionType.RELEASE ? EventAction.PUBLISHED : EventAction.PRERELEASED)
				.project(FeedProject.builder().name(slug).url(SITE + slug).visibility(Visibility.PUBLIC).build())
				.reference(number)
				.title(named ? name : null)
				.url(SITE + slug + "/version/" + version.getId())
				.summary(version.getChangelog())
				.build();
	}
}
