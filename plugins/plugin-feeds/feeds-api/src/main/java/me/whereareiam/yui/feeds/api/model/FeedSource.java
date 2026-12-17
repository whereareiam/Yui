package me.whereareiam.yui.feeds.api.model;

import lombok.Builder;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The outside service an event comes from, as a route that posts as the service shows it.
 *
 * <pre>{@code
 * FeedSource.builder().key("github").name("GitHub").icon("https://avatars.githubusercontent.com/u/9919?s=256").build();
 * }</pre>
 */
@Getter
@Builder
public final class FeedSource {
	/**
	 * Its key, which {@code feeds:source} matches: {@code github}, {@code forgejo}, {@code modrinth}, {@code rss}.
	 */
	private final @NotNull String key;
	/**
	 * Its name, which a post made as the service is signed with: {@code GitHub}, or a news feed's name.
	 */
	private final @NotNull String name;
	/**
	 * Where its logo is, which a post made as the service shows as its avatar; null to show the channel webhook's own.
	 * Discord shows PNG, JPEG, GIF and WebP, not SVG.
	 */
	private final @Nullable String icon;
	/**
	 * What heads an event embed. Announcements and digests have their own presentation.
	 */
	@Builder.Default
	private final @NotNull Heading heading = Heading.PROJECT;

	public enum Heading {
		/** Link the project above the event and sign the footer with the sender. */
		PROJECT,
		/** Link the sender above the event and identify the project in the title. */
		SENDER
	}
}
