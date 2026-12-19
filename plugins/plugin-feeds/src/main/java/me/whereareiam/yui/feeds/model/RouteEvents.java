package me.whereareiam.yui.feeds.model;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.deser.std.StdDeserializer;
import me.whereareiam.yui.api.model.config.style.embed.Embed;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A route's {@code events}: the events it takes, each a kind ({@code pull_request}), which takes its every action, or a
 * kind and one action ({@code pull_request.merged}), and the embed it posts it with. A list takes the events with
 * Feeds' own embeds; a map gives each an embed of {@code style/embeds.yml} by name, or one written in place, which takes
 * what it leaves unset from the embed its {@code extends} names; {@code ~} keeps Feeds' own.
 *
 * <pre>{@code
 * events: [push, pull_request, issue]
 *
 * events:
 *   push: ~
 *   issue: my-issue
 *   issue.closed: { extends: my-issue, color: "#000000" }
 * }</pre>
 */
@JsonDeserialize(using = RouteEvents.Reader.class)
public final class RouteEvents {
	private final @NotNull List<Entry> entries;

	/**
	 * @param entries the events in the file's order
	 */
	public RouteEvents(@NotNull List<Entry> entries) {
		this.entries = List.copyOf(entries);
	}

	/**
	 * @param filters events the route takes with Feeds' own embeds
	 * @return the events
	 */
	public static @NotNull RouteEvents of(@NotNull EventFilter... filters) {
		return new RouteEvents(List.of(filters).stream().map(filter -> new Entry(filter, null)).toList());
	}

	/**
	 * @return the events in the file's order
	 */
	public @NotNull List<Entry> all() {
		return entries;
	}

	/**
	 * @param event an event
	 * @return whether one of the entries takes it
	 */
	public boolean takes(@NotNull FeedEvent event) {
		return entries.stream().anyMatch(entry -> entry.filter().takes(event));
	}

	/**
	 * @param event an event the route takes
	 * @return the embed of the entry that takes it, one of its kind and action before one of its kind; empty when that
	 * entry posts it with Feeds' own
	 */
	public @NotNull Optional<Embed> embed(@NotNull FeedEvent event) {
		return entries.stream()
				.filter(entry -> entry.filter().takes(event))
				.max(Comparator.comparing(entry -> entry.filter().getAction() != null))
				.map(Entry::embed);
	}

	@Override
	public String toString() {
		return entries.stream().map(entry -> entry.filter().toString()).toList().toString();
	}

	/**
	 * One event a route takes, and the embed it posts it with; null for Feeds' own.
	 */
	public record Entry(@NotNull EventFilter filter, @Nullable Embed embed) {
	}

	/**
	 * Reads {@code events} as a list of events, or as a map of each event to its embed.
	 */
	static final class Reader extends StdDeserializer<RouteEvents> {
		Reader() {
			super(RouteEvents.class);
		}

		@Override
		public RouteEvents deserialize(JsonParser parser, DeserializationContext context) throws IOException {
			JsonNode node = parser.readValueAsTree();
			if (node.isObject()) return mapped(parser, node);
			if (!node.isArray() && !node.isTextual()) throw context.weirdStringException(node.toString(), RouteEvents.class,
					"write a list of events, or a map of them to embeds");

			List<Entry> entries = new ArrayList<>();
			for (JsonNode event : node.isArray() ? node : List.of(node)) entries.add(new Entry(EventFilter.of(event.asText()), null));

			return new RouteEvents(entries);
		}

		private static RouteEvents mapped(JsonParser parser, JsonNode node) throws IOException {
			List<Entry> entries = new ArrayList<>();
			for (Map.Entry<String, JsonNode> event : node.properties())
				entries.add(new Entry(EventFilter.of(event.getKey()), embed(parser, event.getValue())));

			return new RouteEvents(entries);
		}

		private static @Nullable Embed embed(JsonParser parser, JsonNode node) throws IOException {
			if (node.isNull()) return null;
			if (node.isTextual()) return Embed.of(node.asText());

			return parser.getCodec().treeToValue(node, Embed.class);
		}
	}
}
