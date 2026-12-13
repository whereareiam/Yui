package me.whereareiam.yui.feeds.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import me.whereareiam.yui.api.config.ConfigId;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * {@code plugins/feeds/settings.yml}: the routes that post events to channels, in order, and the senders whose events
 * nobody reads. Within one channel the first route that takes an event posts it, so it never posts twice in one place.
 *
 * <pre>{@code
 * ignored-senders: ["dependabot[bot]", "renovate[bot]"]
 * routes:
 *   releases:
 *     when:
 *       - feeds:visibility: public
 *     events: [release]
 *     channel: announcements
 *   stars:
 *     events: [star, fork, watch]
 *     channel: development
 *     digest: 1d
 * }</pre>
 */
@Getter
public class FeedSettings {
	private static final List<String> BOTS = List.of("dependabot[bot]", "renovate[bot]", "github-actions[bot]");

	/**
	 * Senders whose events are dropped, by name at their service, in any case.
	 */
	private final @NotNull List<String> ignoredSenders;
	private final @NotNull Map<ConfigId, RouteSettings> routes;

	public FeedSettings() {
		this(null, null);
	}

	@JsonCreator
	public FeedSettings(
			@JsonProperty("ignored-senders") @Nullable List<String> ignoredSenders,
			@JsonProperty("routes") @Nullable Map<ConfigId, RouteSettings> routes
	) {
		this.ignoredSenders = List.copyOf(ignoredSenders == null ? BOTS : ignoredSenders);
		this.routes = routes == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(routes));
	}

	/**
	 * @param sender a sender's name, or null for an event without one
	 * @return whether their events are dropped
	 */
	public boolean ignores(@Nullable String sender) {
		return sender != null && ignoredSenders.stream().anyMatch(ignored -> ignored.equalsIgnoreCase(sender));
	}
}
