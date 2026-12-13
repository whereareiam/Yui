package me.whereareiam.yui.assistant.transcript;

import lombok.RequiredArgsConstructor;
import me.whereareiam.parley.Transcript;
import me.whereareiam.parley.model.chat.Exchange;
import me.whereareiam.parley.model.chat.Speaker;
import me.whereareiam.parley.model.chat.Utterance;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * The history of a channel or a thread, read from Discord before each answer, so edits and deletions count and
 * nothing is kept twice. Messages without text, such as a bare image, are left out.
 */
@RequiredArgsConstructor
public final class DiscordTranscript implements Transcript {
	private final @NotNull JDA jda;

	/**
	 * Reads the messages before the one being answered; it blocks, so it runs on the thread the answer runs on.
	 *
	 * @param exchange the message being answered
	 * @param limit    the most messages to read
	 * @return the messages, oldest first; none when the channel is gone
	 */
	@Override
	public @NotNull List<Utterance> recent(@NotNull Exchange exchange, int limit) {
		MessageChannel channel = jda.getChannelById(MessageChannel.class, exchange.getScope().getId());
		if (channel == null || limit <= 0) return List.of();

		List<Message> messages = channel.getHistoryBefore(exchange.getId(), Math.min(limit, 100)).complete().getRetrievedHistory();

		return messages.reversed().stream()
				.filter(message -> !message.getContentDisplay().isBlank())
				.map(message -> utterance(message, jda.getSelfUser().getIdLong()))
				.toList();
	}

	/**
	 * Who wrote a Discord message: its author by id, under the name the server shows.
	 *
	 * @param message the message
	 * @return the speaker
	 */
	public static @NotNull Speaker speaker(@NotNull Message message) {
		String name = message.getMember() == null ? message.getAuthor().getEffectiveName() : message.getMember().getEffectiveName();

		return new Speaker(message.getAuthor().getId(), name);
	}

	private static Utterance utterance(Message message, long self) {
		boolean fromAgent = message.getAuthor().getIdLong() == self;

		return new Utterance(speaker(message), message.getContentDisplay(), fromAgent, message.getTimeCreated().toInstant());
	}
}
