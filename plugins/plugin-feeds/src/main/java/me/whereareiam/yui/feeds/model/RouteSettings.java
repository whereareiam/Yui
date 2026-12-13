package me.whereareiam.yui.feeds.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import me.whereareiam.conditia.model.Requirements;
import me.whereareiam.yui.api.atlas.ref.ChannelRef;
import me.whereareiam.yui.api.model.type.Duration;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import me.whereareiam.yui.feeds.api.type.EventKind;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * One route of {@code settings.yml}: which events it takes and the channel it posts them to.
 *
 * <pre>{@code
 * when:
 *   - feeds:visibility: public
 * events: [release, pull_request.merged]
 * channel: announcements
 * }</pre>
 */
@Getter
public class RouteSettings {
	/**
	 * The kinds a digest sums up instead of posting each event.
	 */
	public static final Set<EventKind> DIGESTED = EnumSet.of(EventKind.STAR, EventKind.FORK, EventKind.WATCH);

	/**
	 * The conditions about the event, all of which hold for the route to take it; none for every event.
	 */
	private final @NotNull Requirements when;
	private final @NotNull List<EventFilter> events;
	/**
	 * Where it posts, by Atlas name or id.
	 */
	private final @NotNull ChannelRef channel;
	/**
	 * How long stars, forks and watches are summed up before one post tells them; null to post each.
	 */
	private final @Nullable Duration digest;

	@JsonCreator
	public RouteSettings(
			@JsonProperty("when") @Nullable Requirements when,
			@JsonProperty("events") @Nullable List<EventFilter> events,
			@JsonProperty("channel") @Nullable ChannelRef channel,
			@JsonProperty("digest") @Nullable Duration digest
	) {
		if (events == null || events.isEmpty()) throw new IllegalArgumentException("A route names no events");

		this.when = when == null ? Requirements.none() : when;
		this.events = List.copyOf(events);
		this.channel = Objects.requireNonNull(channel, "A route names no channel");
		this.digest = digest;
	}

	/**
	 * @param event an event
	 * @return whether one of the route's {@code events} takes it, before its conditions
	 */
	public boolean takes(@NotNull FeedEvent event) {
		return events.stream().anyMatch(filter -> filter.takes(event));
	}

	/**
	 * @param event an event the route takes
	 * @return whether the route sums it up in a digest rather than posting it
	 */
	public boolean digests(@NotNull FeedEvent event) {
		return digest != null && DIGESTED.contains(event.getKind());
	}
}
