package me.whereareiam.yui.feeds.post;

import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import me.whereareiam.yui.feeds.api.type.EventAction;
import me.whereareiam.yui.feeds.message.GeneratedPostMessages;
import me.whereareiam.yui.feeds.message.PostMessages;
import me.whereareiam.yui.feeds.post.presentation.EventPresentation;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.utils.messages.MessageCreateBuilder;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Renders a release as an announcement: the release notes' own heading, or one of the project and the release when
 * they open with none, then the notes' first paragraph, and link buttons to the project's site, the changes since the
 * previous release and the release itself, each where the event knows it.
 *
 * <pre>{@code
 * # Update 3.0.1 - Fixes for Logins, Clusters and SQLite
 *
 * Identica 3.0.1 fixes players left without a prompt or reason on the auth server, …
 *
 * [Download] [Changes since 3.0.0] [Release notes]
 * }</pre>
 */
@Component
@RequiredArgsConstructor
public class AnnouncementView {
	/**
	 * The most characters of the notes' first paragraph a post shows, so that the heading and a mention still fit in
	 * Discord's 2000.
	 */
	static final int PARAGRAPH = 1500;

	private static final int HEADING = 256;
	private static final int LABEL = 80;
	private static final Pattern COMMENTS = Pattern.compile("(?s)<!--.*?-->");
	private static final PostMessages.Announcement MESSAGES = new GeneratedPostMessages().announcement();

	private final @NotNull TextService texts;

	/**
	 * @param event a release
	 * @return its announcement, without a mention
	 */
	public @NotNull MessageCreateBuilder render(@NotNull FeedEvent event) {
		List<String> lines = lines(event.getSummary());
		String heading = heading(lines);
		String paragraph = paragraph(heading == null ? lines : lines.subList(1, lines.size()));

		StringBuilder content = new StringBuilder(heading == null ? ownHeading(event) : heading);
		if (paragraph != null) content.append("\n\n").append(EventPresentation.shorten(paragraph, PARAGRAPH));

		MessageCreateBuilder message = new MessageCreateBuilder().setContent(content.toString());
		List<Button> buttons = buttons(event);
		if (!buttons.isEmpty()) message.setComponents(ActionRow.of(buttons));

		return message;
	}

	private String ownHeading(FeedEvent event) {
		String name = event.getProject().getName();
		String project = name.substring(name.lastIndexOf('/') + 1);
		String subject = EventTitles.subject(event);

		return EventPresentation.shorten(texts.resolve(event.getAction() == EventAction.PRERELEASED
				? MESSAGES.prereleased(project, subject)
				: MESSAGES.published(project, subject)), HEADING);
	}

	private List<Button> buttons(FeedEvent event) {
		String previous = event.getPrevious();
		List<Link> links = List.of(
				new Link(event.getProject().getHomepage(), MESSAGES.download()),
				new Link(previous == null ? null : event.getChanges(), MESSAGES.changes(Objects.requireNonNullElse(previous, ""))),
				new Link(event.getUrl(), MESSAGES.notes()));

		return links.stream()
				.filter(link -> link.url() != null)
				.map(link -> Button.link(link.url(), EventPresentation.shorten(texts.resolve(link.label()), LABEL)))
				.toList();
	}

	/**
	 * @param notes release notes, or null when there are none
	 * @return their lines, without HTML comments and the blank lines they open with
	 */
	static @NotNull List<String> lines(@Nullable String notes) {
		if (notes == null) return List.of();

		List<String> lines = COMMENTS.matcher(notes).replaceAll("").replace("\r\n", "\n").lines().toList();
		int first = 0;
		while (first < lines.size() && lines.get(first).isBlank()) first++;

		return lines.subList(first, lines.size());
	}

	/**
	 * @param lines the notes' lines, from their first that is not blank
	 * @return their heading, the first line when it is a heading of the first level, or null when they open otherwise
	 */
	static @Nullable String heading(@NotNull List<String> lines) {
		if (lines.isEmpty() || !lines.getFirst().startsWith("# ")) return null;

		return EventPresentation.shorten(lines.getFirst().strip(), HEADING);
	}

	/**
	 * @param lines the notes' lines after their heading
	 * @return their first paragraph: the first lines together that are neither blank nor a heading, or null when there
	 * are none
	 */
	static @Nullable String paragraph(@NotNull List<String> lines) {
		List<String> paragraph = lines.stream()
				.dropWhile(line -> !text(line))
				.takeWhile(AnnouncementView::text)
				.map(String::stripTrailing)
				.toList();

		return paragraph.isEmpty() ? null : String.join("\n", paragraph);
	}

	private static boolean text(String line) {
		return !line.isBlank() && !line.stripLeading().startsWith("#");
	}

	/**
	 * A button's place and label, left out when it has no place.
	 */
	private record Link(@Nullable String url, @NotNull Message label) {
	}
}
