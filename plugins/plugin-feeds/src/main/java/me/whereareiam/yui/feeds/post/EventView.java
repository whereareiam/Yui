package me.whereareiam.yui.feeds.post;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.config.style.StyleColor;
import me.whereareiam.yui.feeds.api.model.FeedCommit;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import me.whereareiam.yui.feeds.api.model.FeedSource;
import me.whereareiam.yui.feeds.api.type.EventAction;
import me.whereareiam.yui.feeds.api.type.EventKind;
import me.whereareiam.yui.feeds.message.ActivityMessages;
import me.whereareiam.yui.feeds.message.GeneratedActivityMessages;
import me.whereareiam.yui.feeds.message.GeneratedPostMessages;
import me.whereareiam.yui.feeds.message.PostMessages;
import me.whereareiam.yui.feeds.model.PostColors;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * An event embed. A project heading leaves the sender in the footer. A sender heading puts the project
 * in the linked title and keeps the subject and branches together in the description.
 */
@Component
@RequiredArgsConstructor
public class EventView {
	/**
	 * The most commits a push's post lists.
	 */
	static final int COMMITS = 5;

	/**
	 * The most characters of a subject's own words a post shows.
	 */
	static final int SUMMARY = 300;

	private static final PostMessages MESSAGES = new GeneratedPostMessages();
	private static final ActivityMessages ACTIVITY = new GeneratedActivityMessages();

	private final @NotNull TextService texts;
	private final @NotNull PostEmbeds embeds;

	/**
	 * @param event an event
	 * @return its post
	 */
	public @NotNull MessageEmbed render(@NotNull FeedEvent event) {
		EmbedBuilder embed = embeds.start(colors -> color(colors, event));
		String title = texts.resolve(EventTitles.of(event));
		if (event.getSource().getHeading() == FeedSource.Heading.SENDER) {
			String sender = event.getSender();
			if (sender != null && !sender.isBlank())
				embed.setAuthor(shorten(sender, MessageEmbed.AUTHOR_MAX_LENGTH), event.getSenderUrl(), event.getSenderAvatar());
			title = activityTitle(event, title);
		} else {
			embed.setAuthor(shorten(event.getProject().getName(), MessageEmbed.AUTHOR_MAX_LENGTH), event.getProject().getUrl());
			String footer = footer(event);
			if (footer != null) embed.setFooter(shorten(footer, MessageEmbed.TEXT_MAX_LENGTH));
		}

		embed.setTitle(shorten(title, MessageEmbed.TITLE_MAX_LENGTH), event.getUrl());
		String description = description(event);
		if (description != null && !description.isBlank())
			embed.setDescription(shorten(description, MessageEmbed.DESCRIPTION_MAX_LENGTH));

		return embed.build();
	}

	private static String activityTitle(FeedEvent event, String title) {
		String project = event.getProject().getName();
		if (event.getKind() == EventKind.PUSH && event.getBranch() != null) project += ":" + event.getBranch();

		// Reserve up to half of the title for the action even on a very long branch.
		int space = MessageEmbed.TITLE_MAX_LENGTH - Math.min(title.length(), MessageEmbed.TITLE_MAX_LENGTH / 2) - 3;
		return "[" + shorten(project, space) + "] " + title;
	}

	private static @Nullable StyleColor color(PostColors colors, FeedEvent event) {
		boolean activity = event.getSource().getHeading() == FeedSource.Heading.SENDER;
		return switch (event.getKind()) {
			case RELEASE -> colors.getReleased();
			case WORKFLOW_FAILED -> colors.getFailed();
			case PUSH -> activity ? colors.getPush() : colors.getOther();
			case ISSUE -> activity && event.getAction() == EventAction.CLOSED ? colors.getClosedIssue() : colors.getOther();
			default -> merged(event) ? colors.getMerged() : colors.getOther();
		};
	}

	private static boolean merged(FeedEvent event) {
		return event.getKind() == EventKind.PULL_REQUEST && event.getAction() == EventAction.MERGED;
	}

	private @Nullable String description(FeedEvent event) {
		return switch (event.getKind()) {
			case PUSH -> commits(event);
			case WORKFLOW_FAILED -> event.getBranch() == null ? null : texts.resolve(MESSAGES.workflowBranch(event.getBranch()));
			case PULL_REQUEST, ISSUE, DISCUSSION, COMMENT -> conversation(event);
			default -> summary(event.getSummary());
		};
	}

	private @Nullable String conversation(FeedEvent event) {
		if (event.getSource().getHeading() == FeedSource.Heading.PROJECT)
			return summary(merged(event) ? event.getTitle() : event.getSummary());

		List<String> lines = new ArrayList<>();
		String title = summary(event.getTitle());
		if (event.getReference() != null && title != null) lines.add(title);
		String body = summary(event.getSummary());
		if (body != null) lines.add(body);
		if (merged(event) && event.getBase() != null)
			lines.add(texts.resolve(event.getBranch() == null ? ACTIVITY.into(event.getBase())
					: ACTIVITY.branches(event.getBranch(), event.getBase())));

		return String.join("\n", lines);
	}

	private static @Nullable String summary(@Nullable String text) {
		return text == null || text.isBlank() ? null : shorten(text.strip(), SUMMARY);
	}

	private String commits(FeedEvent event) {
		List<FeedCommit> commits = event.getCommits();
		List<String> lines = new ArrayList<>();
		commits.stream().limit(COMMITS).forEach(commit -> lines.add(commitLine(event, commit)));
		if (commits.size() > COMMITS) lines.add(texts.resolve(MESSAGES.moreCommits(commits.size() - COMMITS)));

		return String.join("\n", lines);
	}

	private String commitLine(FeedEvent event, FeedCommit commit) {
		String sha = commit.getSha().substring(0, Math.min(7, commit.getSha().length()));
		String message = commit.getMessage().lines().findFirst().orElse("");
		String author = commit.getAuthor();
		if (event.getSource().getHeading() == FeedSource.Heading.SENDER
				&& (author == null || author.isBlank() || author.equalsIgnoreCase(event.getSender())))
			return texts.resolve(MESSAGES.commitBySender(sha, commit.getUrl(), message));

		return texts.resolve(MESSAGES.commit(sha, commit.getUrl(), message, Objects.requireNonNullElse(author, "?")));
	}

	// Who did it; for a merged pull request also the branch it came from and the one it went into.
	private @Nullable String footer(FeedEvent event) {
		if (!merged(event) || event.getBranch() == null || event.getBase() == null) return event.getSender();

		String branches = texts.resolve(MESSAGES.pullRequest().branches(event.getBranch(), event.getBase()));
		return event.getSender() == null ? branches : event.getSender() + " · " + branches;
	}

	/**
	 * @param text a text
	 * @param most the most characters it may have
	 * @return the text, cut at the last space before the limit and ended with {@code …} when it is longer
	 */
	static @NotNull String shorten(@NotNull String text, int most) {
		if (text.length() <= most) return text;

		int end = most - 1;
		if (Character.isHighSurrogate(text.charAt(end - 1))) end--;
		String cut = text.substring(0, end);
		int space = cut.lastIndexOf(' ');

		return (space > most / 2 ? cut.substring(0, space) : cut) + "…";
	}
}
