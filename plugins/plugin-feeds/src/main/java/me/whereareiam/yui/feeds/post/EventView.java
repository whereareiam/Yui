package me.whereareiam.yui.feeds.post;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.feeds.api.model.FeedCommit;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import me.whereareiam.yui.feeds.api.model.FeedSender;
import me.whereareiam.yui.feeds.api.type.EventAction;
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
 * An event's post, as GitHub's own posts in Discord look: headed by who did it, with their picture and profile, titled
 * by a short phrase of what happened that links it, with the commits of a push or a short plain excerpt of what the
 * subject says, and below the project's full name and the subject's labels. A push, star, fork or watch names its
 * repository in its title, so it has no footer. Its colour is of its kind and action, see {@link PostColors}.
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
	static final int EXCERPT = 200;

	/**
	 * The most characters of a commit's first line a push's post shows, as GitHub shows them.
	 */
	static final int COMMIT_LINE = 50;

	private static final PostMessages MESSAGES = new GeneratedPostMessages();

	private final @NotNull TextService texts;
	private final @NotNull PostEmbeds embeds;

	/**
	 * @param event an event
	 * @return its post
	 */
	public @NotNull MessageEmbed render(@NotNull FeedEvent event) {
		EmbedBuilder embed = embeds.start(colors -> colors.of(event))
				.setTitle(PostText.shorten(texts.resolve(EventTitles.of(event)), MessageEmbed.TITLE_MAX_LENGTH), event.getUrl());
		FeedSender sender = event.getSender();
		if (sender != null)
			embed.setAuthor(PostText.shorten(sender.getName(), MessageEmbed.AUTHOR_MAX_LENGTH), sender.getUrl(), sender.getAvatar());

		String description = description(event);
		if (description != null) embed.setDescription(description);
		if (signed(event))
			embed.setFooter(PostText.shorten(footer(event), MessageEmbed.TEXT_MAX_LENGTH));

		return embed.build();
	}

	/**
	 * @param sha a commit's id
	 * @return its first seven characters, as a post shows it
	 */
	static @NotNull String sha(@NotNull String sha) {
		return sha.substring(0, Math.min(7, sha.length()));
	}

	/**
	 * @param message a commit's message
	 * @return its first line, cut at {@link #COMMIT_LINE} characters and ended with {@code …} when it is longer
	 */
	static @NotNull String commitLine(@NotNull String message) {
		String line = message.lines().findFirst().orElse("").strip();

		return line.length() <= COMMIT_LINE ? line : line.substring(0, COMMIT_LINE - 1) + "…";
	}

	// Whether the post names its project below, which it does unless its title names the repository already.
	private static boolean signed(FeedEvent event) {
		return switch (event.getKind()) {
			case STAR, FORK, WATCH -> false;
			case PUSH -> event.getAction() != EventAction.PUSHED;
			default -> true;
		};
	}

	private @Nullable String description(FeedEvent event) {
		return switch (event.getKind()) {
			case PUSH -> event.getCommits().isEmpty() ? null : commits(event.getCommits());
			case WORKFLOW_FAILED -> event.getBranch() == null ? null : texts.resolve(MESSAGES.workflowBranch(event.getBranch()));
			case STAR, FORK, WATCH -> null;
			default -> excerpt(event);
		};
	}

	private String commits(List<FeedCommit> commits) {
		PostMessages.Push push = MESSAGES.push();
		List<String> lines = new ArrayList<>();
		commits.stream().limit(COMMITS).forEach(commit -> lines.add(texts.resolve(push.commit(sha(commit.getSha()), commit.getUrl(),
				commitLine(commit.getMessage()), Objects.requireNonNullElse(commit.getAuthor(), "?")))));
		if (commits.size() > COMMITS) lines.add(texts.resolve(push.more(commits.size() - COMMITS)));

		return String.join("\n", lines);
	}

	// What the subject says, as a plain excerpt.
	private static @Nullable String excerpt(FeedEvent event) {
		String summary = event.getSummary() == null ? "" : PostText.excerpt(event.getSummary(), EXCERPT);

		return summary.isEmpty() ? null : summary;
	}

	// The project's full name, followed by the subject's labels, such as "whereareiam/Yui · bug, forms".
	private static String footer(FeedEvent event) {
		String project = event.getProject().getName();

		return event.getLabels().isEmpty() ? project : project + " · " + String.join(", ", event.getLabels());
	}
}
