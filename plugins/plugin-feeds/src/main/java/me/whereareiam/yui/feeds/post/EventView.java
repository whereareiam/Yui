package me.whereareiam.yui.feeds.post;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.config.style.StyleColor;
import me.whereareiam.yui.feeds.api.model.FeedCommit;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import me.whereareiam.yui.feeds.api.type.EventAction;
import me.whereareiam.yui.feeds.api.type.EventKind;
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
 * An event's post: an embed headed by its project, titled by what happened and linking it, with the commits of a push,
 * a merged pull request's title or a few lines of what the subject says, and who did it below. Only an outcome, a
 * release, a merge or a failed workflow, has a colour of its own.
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

	private final @NotNull TextService texts;
	private final @NotNull PostEmbeds embeds;

	/**
	 * @param event an event
	 * @return its post
	 */
	public @NotNull MessageEmbed render(@NotNull FeedEvent event) {
		EmbedBuilder embed = embeds.start(colors -> color(colors, event))
				.setAuthor(shorten(event.getProject().getName(), MessageEmbed.AUTHOR_MAX_LENGTH), event.getProject().getUrl())
				.setTitle(shorten(texts.resolve(EventTitles.of(event)), MessageEmbed.TITLE_MAX_LENGTH), event.getUrl());

		String description = description(event);
		if (description != null) embed.setDescription(description);
		String footer = footer(event);
		if (footer != null) embed.setFooter(shorten(footer, MessageEmbed.TEXT_MAX_LENGTH));

		return embed.build();
	}

	private static @Nullable StyleColor color(PostColors colors, FeedEvent event) {
		return switch (event.getKind()) {
			case RELEASE -> colors.getReleased();
			case WORKFLOW_FAILED -> colors.getFailed();
			default -> merged(event) ? colors.getMerged() : colors.getOther();
		};
	}

	private static boolean merged(FeedEvent event) {
		return event.getKind() == EventKind.PULL_REQUEST && event.getAction() == EventAction.MERGED;
	}

	private @Nullable String description(FeedEvent event) {
		if (merged(event)) return event.getTitle() == null ? null : shorten(event.getTitle(), SUMMARY);

		return switch (event.getKind()) {
			case PUSH -> commits(event.getCommits());
			case WORKFLOW_FAILED -> event.getBranch() == null ? null : texts.resolve(MESSAGES.workflowBranch(event.getBranch()));
			default -> event.getSummary() == null || event.getSummary().isBlank() ? null : shorten(event.getSummary().strip(), SUMMARY);
		};
	}

	private String commits(List<FeedCommit> commits) {
		List<String> lines = new ArrayList<>();
		commits.stream().limit(COMMITS).forEach(commit -> lines.add(texts.resolve(MESSAGES.commit(
				commit.getSha().substring(0, Math.min(7, commit.getSha().length())), commit.getUrl(),
				commit.getMessage().lines().findFirst().orElse(""), Objects.requireNonNullElse(commit.getAuthor(), "?")))));
		if (commits.size() > COMMITS) lines.add(texts.resolve(MESSAGES.moreCommits(commits.size() - COMMITS)));

		return String.join("\n", lines);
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

		String cut = text.substring(0, most - 1);
		int space = cut.lastIndexOf(' ');

		return (space > most / 2 ? cut.substring(0, space) : cut) + "…";
	}
}
