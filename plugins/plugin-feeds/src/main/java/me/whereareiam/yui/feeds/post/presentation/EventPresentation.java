package me.whereareiam.yui.feeds.post.presentation;

import lombok.RequiredArgsConstructor;
import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.config.style.StyleColor;
import me.whereareiam.yui.feeds.api.model.FeedCommit;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import me.whereareiam.yui.feeds.message.GeneratedPostMessages;
import me.whereareiam.yui.feeds.message.PostMessages;
import me.whereareiam.yui.feeds.model.PostColors;
import me.whereareiam.yui.feeds.post.EventTitles.Title;
import me.whereareiam.yui.feeds.post.PostEmbeds;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Renders event embeds with common Discord limits, commit lists and outcome colours.
 */
@RequiredArgsConstructor
public abstract sealed class EventPresentation permits ProjectPresentation, ActivityPresentation {
	static final int COMMITS = 5;
	static final int SUMMARY = 300;
	static final PostMessages POSTS = new GeneratedPostMessages();

	final @NotNull TextService texts;
	private final @NotNull PostEmbeds embeds;

	public final @NotNull MessageEmbed render(@NotNull FeedEvent event, @NotNull Title title) {
		EmbedBuilder embed = embeds.start(colors -> color(title, colors));
		heading(embed, event, title);
		embed.setTitle(shorten(title(event, title), MessageEmbed.TITLE_MAX_LENGTH), event.getUrl());

		String description = description(event, title);
		if (description != null && !description.isBlank())
			embed.setDescription(shorten(description, MessageEmbed.DESCRIPTION_MAX_LENGTH));

		return embed.build();
	}

	abstract void heading(EmbedBuilder embed, FeedEvent event, Title title);

	abstract String title(FeedEvent event, Title title);

	abstract @Nullable String conversation(FeedEvent event, Title title);

	@Nullable StyleColor color(Title title, PostColors colors) {
		return switch (title) {
			case RELEASED, PRERELEASED -> colors.getReleased();
			case WORKFLOW_FAILED -> colors.getFailed();
			case PR_MERGED -> colors.getMerged();
			default -> colors.getOther();
		};
	}

	private @Nullable String description(FeedEvent event, Title title) {
		return switch (title) {
			case PUSH -> commits(event);
			case WORKFLOW_FAILED -> event.getBranch() == null ? null : texts.resolve(POSTS.workflowBranch(event.getBranch()));
			case RELEASED, PRERELEASED, STAR, FORK, WATCH, ENTRY -> summary(event.getSummary());
			default -> conversation(event, title);
		};
	}

	static @Nullable String summary(@Nullable String text) {
		return text == null || text.isBlank() ? null : shorten(text.strip(), SUMMARY);
	}

	private String commits(FeedEvent event) {
		List<FeedCommit> commits = event.getCommits();
		List<String> lines = new ArrayList<>();
		for (FeedCommit commit : commits.subList(0, Math.min(commits.size(), COMMITS))) {
			String sha = commit.getSha().substring(0, Math.min(7, commit.getSha().length()));
			String message = commit.getMessage().lines().findFirst().orElse("");
			lines.add(texts.resolve(commit(event, commit, sha, message)));
		}
		if (commits.size() > COMMITS) lines.add(texts.resolve(POSTS.moreCommits(commits.size() - COMMITS)));

		return String.join("\n", lines);
	}

	Message commit(FeedEvent event, FeedCommit commit, String sha, String message) {
		return POSTS.commit(sha, commit.getUrl(), message, Objects.requireNonNullElse(commit.getAuthor(), "?"));
	}

	/**
	 * Shortens a post or announcement at a word boundary when possible, preserving surrogate pairs.
	 */
	public static @NotNull String shorten(@NotNull String text, int most) {
		if (text.length() <= most) return text;

		int end = most - 1;
		if (Character.isHighSurrogate(text.charAt(end - 1))) end--;
		String cut = text.substring(0, end);
		int space = cut.lastIndexOf(' ');

		return (space > most / 2 ? cut.substring(0, space) : cut) + "…";
	}
}
