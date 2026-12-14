package me.whereareiam.yui.assistant.transcript;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.messages.MessageSnapshot;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * A Discord message as an agent reads it: what it says, after a note on a line of its own, in square brackets, of whom
 * it replies to with an excerpt of what they said, and of what it forwards. A note is about the message, never part of
 * what its author wrote, and the agent's own messages carry none: they always answer the message they reply to, and a
 * note in its own lines would be one more thing for the model to write like. The message replied to comes with the
 * message itself, so it is read however old it is, also beyond the history an agent reads. Text written in from other
 * messages has every mention written out, as an answer has.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class MessageText {
	/**
	 * The most characters of an excerpt of another message.
	 */
	static final int EXCERPT = 200;

	private static final Pattern MENTION = Pattern.compile("@(?:everyone|here)\\b|<(?:@[!&]?|#)\\d+>");

	/**
	 * @param message a message
	 * @param agent   the user id of the agent, whose own messages carry no notes
	 * @return what it says as an agent reads it, each note on a line before it; empty when it says nothing an agent can
	 * read, such as a bare image
	 */
	public static @NotNull String of(@NotNull Message message, long agent) {
		String own = message.getContentDisplay().strip();
		if (message.getAuthor().getIdLong() == agent) return own;

		List<String> lines = new ArrayList<>();
		Message replied = message.getReferencedMessage();
		if (replied != null)
			lines.add("[a reply to " + DiscordTranscript.speaker(replied).getName() + ", who wrote: \"" + excerpt(said(replied)) + "\"]");
		for (MessageSnapshot forwarded : message.getMessageSnapshots()) {
			String text = forwarded(forwarded);
			if (!text.isBlank()) lines.add("[forwarded from elsewhere: \"" + excerpt(text) + "\"]");
		}
		if (!own.isEmpty()) lines.add(own);

		return String.join("\n", lines);
	}

	/**
	 * A text with {@code @everyone}, {@code @here} and the codes of user, role and channel mentions written out: each
	 * gets a zero-width space after its first sign, so Discord shows it as written instead of as a mention.
	 *
	 * @param text a text
	 * @return the text with every mention written out
	 */
	public static @NotNull String harmless(@NotNull String text) {
		return MENTION.matcher(text)
				.replaceAll(match -> Matcher.quoteReplacement(match.group().charAt(0) + "​" + match.group().substring(1)));
	}

	// What a message says, its text or else its embeds'.
	private static String said(Message message) {
		String text = message.getContentDisplay().strip();

		return text.isEmpty() ? embeds(message.getEmbeds()) : text;
	}

	// What a forwarded message says: its text, which a snapshot has only as written, or else its embeds'.
	private static String forwarded(MessageSnapshot snapshot) {
		String text = harmless(snapshot.getContentRaw().strip());

		return text.isEmpty() ? embeds(snapshot.getEmbeds()) : text;
	}

	private static String embeds(List<MessageEmbed> embeds) {
		return embeds.stream()
				.flatMap(embed -> Stream.of(embed.getTitle(), embed.getDescription()))
				.filter(Objects::nonNull)
				.map(String::strip)
				.filter(text -> !text.isEmpty())
				.map(MessageText::harmless)
				.collect(Collectors.joining(" — "));
	}

	private static String excerpt(String text) {
		String line = text.replaceAll("\\s+", " ");

		return line.length() <= EXCERPT ? line : line.substring(0, EXCERPT - 1).strip() + "…";
	}
}
