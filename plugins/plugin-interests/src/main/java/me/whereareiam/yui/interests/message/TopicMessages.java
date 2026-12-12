package me.whereareiam.yui.interests.message;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Messages;
import me.whereareiam.semantica.declaration.Segment;

/**
 * {@code messages/<locale>/topics.yml}: each topic's name and description, by the id {@code topics.yml} gives it.
 * Topics have no texts until an installation writes them, since their ids are its own; without a name the menu shows
 * the id, without a description none.
 *
 * <pre>{@code
 * development:
 *   name: "Development"
 *   description: "Code, tools and the dev channel"
 * }</pre>
 */
@Messages("interests.topics")
public interface TopicMessages {
	Topic topic(@Segment String id);

	interface Topic {
		Message name();

		Message description();
	}
}
