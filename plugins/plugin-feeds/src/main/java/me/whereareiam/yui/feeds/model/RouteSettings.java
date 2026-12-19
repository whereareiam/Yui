package me.whereareiam.yui.feeds.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.extern.jackson.Jacksonized;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.yui.api.atlas.ref.ChannelRef;
import me.whereareiam.yui.api.atlas.ref.RoleRef;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import me.whereareiam.yui.feeds.api.type.EventKind;
import me.whereareiam.yui.feeds.type.PostLook;
import me.whereareiam.yui.feeds.type.Speaker;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * One route of a file in {@code routes/}: which events it takes, the channel it posts them to and how.
 *
 * <pre>{@code
 * when:
 *   - feeds:project: [whereareiam/Identica]
 * events: [release.published]
 * channel: announcements
 * look: announcement
 * mention: identica
 *
 * events:
 *   push: ~
 *   issue.closed: { extends: "feeds:issue.closed", color: "#24292F" }
 * channel: development
 * }</pre>
 */
@Getter
@Builder
@Jacksonized
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class RouteSettings {
	/**
	 * The kinds a digest sums up instead of posting each event.
	 */
	public static final Set<EventKind> DIGESTED = EnumSet.of(EventKind.STAR, EventKind.FORK, EventKind.WATCH);

	/**
	 * The conditions about the event, all of which hold for the route to take it; none for every event.
	 */
	@Builder.Default
	private final @NotNull Requirements when = Requirements.none();
	/**
	 * The events it takes, and the embed it posts each with.
	 */
	@Builder.Default
	private final @NotNull RouteEvents events = new RouteEvents(List.of());
	/**
	 * Where it posts, by Atlas name or id; a route without one is {@link #fault() at fault}.
	 */
	private final @Nullable ChannelRef channel;
	/**
	 * How long stars, forks and watches are summed up before one post tells them; null to post each.
	 */
	private final @Nullable Duration digest;
	/**
	 * How it posts; an {@link PostLook#ANNOUNCEMENT announcement} only for a route that takes releases alone.
	 */
	@Builder.Default
	private final @NotNull PostLook look = PostLook.EMBED;
	/**
	 * The role its posts mention, by Atlas name or id; null to mention nobody. Only this role is pinged, whatever else
	 * the post says.
	 */
	private final @Nullable RoleRef mention;
	/**
	 * Whom its posts show as their author: Yui, or the service each event comes from. A digest sums up Yui's count, so
	 * Yui posts it either way.
	 */
	@Builder.Default
	@JsonProperty("as")
	private final @NotNull Speaker speaker = Speaker.YUI;

	/**
	 * @return what is wrong with the route, so that it cannot route: no events, no channel, or an announcement of
	 * something else than releases; empty when nothing is
	 */
	public @NotNull Optional<String> fault() {
		if (events.all().isEmpty()) return Optional.of("names no events");
		if (channel == null) return Optional.of("names no channel");
		if (look == PostLook.ANNOUNCEMENT && events.all().stream().anyMatch(entry -> entry.filter().getKind() != EventKind.RELEASE))
			return Optional.of("has the look announcement, which takes releases alone, not " + events);
		if (look == PostLook.ANNOUNCEMENT && events.all().stream().anyMatch(entry -> entry.embed() != null))
			return Optional.of("has the look announcement, which posts a message, so its events take no embeds");

		return Optional.empty();
	}

	/**
	 * @param event an event
	 * @return whether one of the route's {@code events} takes it, before its conditions
	 */
	public boolean takes(@NotNull FeedEvent event) {
		return events.takes(event);
	}

	/**
	 * @param event an event the route takes
	 * @return whether the route sums it up in a digest rather than posting it
	 */
	public boolean digests(@NotNull FeedEvent event) {
		return digest != null && DIGESTED.contains(event.getKind());
	}
}
