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
 * A Discord message as an agent reads it: what it says, after whom it replies to and an excerpt of what they said, and
 * what it forwards. The message replied to comes with the message itself, so it is read however old it is, also beyond
 * the history an agent reads. Text written in from other messages has every mention written out, as an answer has.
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
	 * @return what it says as an agent reads it; empty when it says nothing an agent can read, such as a bare image
	 */
	public static @NotNull String of(@NotNull Message message) {
		List<String> parts = new ArrayList<>();
		Message replied = message.getReferencedMessage();
		if (replied != null)
			parts.add("(replying to " + DiscordTranscript.speaker(replied).getName() + ": \"" + excerpt(said(replied)) + "\")");
		for (MessageSnapshot forwarded : message.getMessageSnapshots()) {
			String text = forwarded(forwarded);
			if (!text.isBlank()) parts.add("forwarded: \"" + excerpt(text) + "\"");
		}
		String own = message.getContentDisplay().strip();
		if (!own.isEmpty()) parts.add(own);

		return String.join(" ", parts);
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
