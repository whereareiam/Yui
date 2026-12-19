package me.whereareiam.yui.feeds.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * {@code plugins/feeds/settings.yml}: the senders whose events nobody reads. The routes are the files of
 * {@code routes/}, see {@link FeedRoutes}; how posts look is {@code style/embeds.yml}'s, see {@link RouteEvents}.
 *
 * <pre>{@code
 * ignored-senders: ["dependabot[bot]", "renovate[bot]"]
 * }</pre>
 */
@Getter
public class FeedSettings {
	private static final List<String> BOTS = List.of("dependabot[bot]", "renovate[bot]", "github-actions[bot]");

	/**
	 * Senders whose events are dropped, by name at their service, in any case.
	 */
	private final @NotNull List<String> ignoredSenders;

	public FeedSettings() {
		this(null);
	}

	@JsonCreator
	public FeedSettings(@JsonProperty("ignored-senders") @Nullable List<String> ignoredSenders) {
		this.ignoredSenders = List.copyOf(ignoredSenders == null ? BOTS : ignoredSenders);
	}

	/**
	 * @param sender a sender's name, or null for an event without one
	 * @return whether their events are dropped
	 */
	public boolean ignores(@Nullable String sender) {
		return sender != null && ignoredSenders.stream().anyMatch(ignored -> ignored.equalsIgnoreCase(sender));
	}
}
