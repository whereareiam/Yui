package me.whereareiam.yui.tickets.ticket;

import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.Fluctlight;
import me.whereareiam.yui.tickets.Tickets;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

/**
 * A topic's name and description, the texts {@code name} and {@code description} under its id in
 * {@code messages/<locale>/topics.yml}; a topic without a name is shown by its id.
 */
@Component
@RequiredArgsConstructor
public class TicketTopics {
	private final @NotNull TextService texts;

	/**
	 * @param topic  a topic's id
	 * @param reader whose language, or {@code null} for the server's
	 * @return its name
	 */
	public @NotNull String name(@NotNull String topic, @Nullable Fluctlight reader) {
		Message name = Message.of(Tickets.ID + ".topics." + topic + ".name");
		if (!texts.has(name)) return topic;

		return reader == null ? texts.resolve(name) : texts.resolve(name, reader);
	}

	/**
	 * @param topic  a topic's id
	 * @param reader whose language
	 * @return its description, or {@code null} when it has none
	 */
	public @Nullable String description(@NotNull String topic, @NotNull Fluctlight reader) {
		Message description = Message.of(Tickets.ID + ".topics." + topic + ".description");

		return texts.has(description) ? texts.resolve(description, reader) : null;
	}
}
