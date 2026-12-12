package me.whereareiam.yui.tickets.model;

import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * {@code plugins/tickets/topics.yml}: the topics a ticket may be about, by id, in the order they are offered and
 * suggested.
 */
public class Topics {
	private final Map<String, Topic> topics;

	public Topics(@NotNull Map<String, Topic> topics) {
		this.topics = Collections.unmodifiableMap(new LinkedHashMap<>(topics));
	}

	/**
	 * @return every topic by id, in the file's order
	 */
	public @NotNull Map<String, Topic> all() {
		return topics;
	}

	/**
	 * @param id a topic's id
	 * @return the topic
	 */
	public @NotNull Optional<Topic> get(@NotNull String id) {
		return Optional.ofNullable(topics.get(id));
	}
}
