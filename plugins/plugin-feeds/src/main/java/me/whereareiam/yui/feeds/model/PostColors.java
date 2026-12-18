package me.whereareiam.yui.feeds.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import me.whereareiam.yui.api.model.config.style.StyleColor;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The colours of the posts, each a palette name or a hex value, or {@code ~} for none: GitHub's own by default. An
 * event's post takes the colour of its kind and action, {@code pull_request.merged}, or else of its kind,
 * {@code comment}, or else none, so that Discord draws its grey. A digest has its own.
 *
 * <pre>{@code
 * colors:
 *   events:
 *     pull_request.merged: "#A371F7"
 *     star: yellow
 *   digest: "#7289DA"
 * }</pre>
 */
@Getter
public class PostColors {
	/**
	 * The colours of events unless the file gives its own, as GitHub's posts in Discord have them; a release keeps
	 * green and a failed workflow red.
	 */
	public static final Map<String, StyleColor> EVENTS = Map.of(
			"issue.opened", StyleColor.hex("#EB6420"),
			"issue.closed", StyleColor.hex("#000000"),
			"pull_request.opened", StyleColor.hex("#38C172"),
			"pull_request.closed", StyleColor.hex("#000000"),
			"pull_request.merged", StyleColor.hex("#6F42C1"),
			"comment", StyleColor.hex("#C0E5A3"),
			"push.pushed", StyleColor.hex("#7289DA"),
			"push.forced", StyleColor.hex("#E03C31"),
			"release", StyleColor.hex("#3FB950"),
			"workflow_failed", StyleColor.hex("#F85149")
	);

	/**
	 * The colour of each kind, or kind and action, of event that has one.
	 */
	private final @NotNull Map<EventFilter, StyleColor> events;
	/**
	 * A digest's; null for none.
	 */
	private final @Nullable StyleColor digest;

	public PostColors() {
		this(null, null);
	}

	/**
	 * @param events the colours of events the file gives, over {@link #EVENTS}, by kind or kind and action; a null one
	 *               takes the default away
	 * @param digest a digest's colour
	 * @throws IllegalArgumentException when a key names no kind, or an action its kind does not have
	 */
	@JsonCreator
	public PostColors(
			@JsonProperty("events") @Nullable Map<String, @Nullable StyleColor> events,
			@JsonProperty("digest") @Nullable StyleColor digest
	) {
		Map<EventFilter, StyleColor> all = new LinkedHashMap<>();
		EVENTS.forEach((key, color) -> all.put(EventFilter.of(key), color));
		if (events != null) events.forEach((key, color) -> {
			EventFilter filter = EventFilter.of(key);
			if (color == null) {
				all.remove(filter);
				return;
			}

			all.put(filter, color);
		});

		this.events = Map.copyOf(all);
		this.digest = digest;
	}

	/**
	 * @param event an event
	 * @return its post's colour: of its kind and action, else of its kind; null for none
	 */
	public @Nullable StyleColor of(@NotNull FeedEvent event) {
		return events.entrySet().stream()
				.filter(entry -> entry.getKey().takes(event))
				.max(Comparator.comparing(entry -> entry.getKey().getAction() != null))
				.map(Map.Entry::getValue)
				.orElse(null);
	}
}
