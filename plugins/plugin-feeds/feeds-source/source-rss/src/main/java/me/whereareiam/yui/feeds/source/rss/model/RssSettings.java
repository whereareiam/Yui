package me.whereareiam.yui.feeds.source.rss.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import me.whereareiam.yui.api.config.ConfigId;
import me.whereareiam.yui.api.model.type.Duration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.net.URI;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * {@code plugins/feeds-rss/settings.yml}: the feeds to watch, each by a name of yours, which {@code feeds:project}
 * matches, and how often to look.
 *
 * <pre>{@code
 * feeds:
 *   minecraft: "https://www.minecraft.net/en-us/feeds/community-content/rss"
 * every: 30m
 * }</pre>
 */
@Getter
public class RssSettings {
	private final @NotNull Map<ConfigId, URI> feeds;
	private final @NotNull Duration every;

	public RssSettings() {
		this(null, null);
	}

	@JsonCreator
	public RssSettings(@JsonProperty("feeds") @Nullable Map<ConfigId, URI> feeds, @JsonProperty("every") @Nullable Duration every) {
		this.feeds = feeds == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(feeds));
		this.every = every == null ? Duration.ofMinutes(30) : every;
	}
}
