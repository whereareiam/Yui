package me.whereareiam.yui.feeds.post.presentation;

import me.whereareiam.semantica.Message;
import me.whereareiam.yui.api.message.TextService;
import me.whereareiam.yui.api.model.config.style.StyleColor;
import me.whereareiam.yui.feeds.api.model.FeedCommit;
import me.whereareiam.yui.feeds.api.model.FeedEvent;
import me.whereareiam.yui.feeds.message.ActivityMessages;
import me.whereareiam.yui.feeds.message.GeneratedActivityMessages;
import me.whereareiam.yui.feeds.model.PostColors;
import me.whereareiam.yui.feeds.post.EventTitles.Title;
import me.whereareiam.yui.feeds.post.PostEmbeds;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Links the sender above a project-prefixed title and shows the subject and branches in the body.
 */
public final class ActivityPresentation extends EventPresentation {
	private static final ActivityMessages ACTIVITY = new GeneratedActivityMessages();

	public ActivityPresentation(@NotNull TextService texts, @NotNull PostEmbeds embeds) {
		super(texts, embeds);
	}

	@Override
	void heading(EmbedBuilder embed, FeedEvent event, Title title) {
		String sender = event.getSender();
		if (sender != null && !sender.isBlank())
			embed.setAuthor(shorten(sender, MessageEmbed.AUTHOR_MAX_LENGTH), event.getSenderUrl(), event.getSenderAvatar());
	}

	@Override
	@Nullable StyleColor color(Title title, PostColors colors) {
		return switch (title) {
			case PUSH -> colors.getPush();
			case ISSUE_CLOSED -> colors.getClosedIssue();
			default -> super.color(title, colors);
		};
	}

	@Override
	String title(FeedEvent event, Title title) {
		String project = event.getProject().getName();
		if (title == Title.PUSH && event.getBranch() != null) project += ":" + event.getBranch();

		String action = texts.resolve(title.activity(ACTIVITY, event));
		int space = MessageEmbed.TITLE_MAX_LENGTH - Math.min(action.length(), MessageEmbed.TITLE_MAX_LENGTH / 2) - 3;
		return "[" + shorten(project, space) + "] " + action;
	}

	@Override
	String conversation(FeedEvent event, Title title) {
		List<String> lines = new ArrayList<>();
		String name = summary(event.getTitle());
		if (event.getReference() != null && name != null) lines.add(name);
		String body = summary(event.getSummary());
		if (body != null) lines.add(body);
		if (title == Title.PR_MERGED && event.getBase() != null)
			lines.add(texts.resolve(event.getBranch() == null ? ACTIVITY.into(event.getBase())
					: ACTIVITY.branches(event.getBranch(), event.getBase())));

		return String.join("\n", lines);
	}

	@Override
	Message commit(FeedEvent event, FeedCommit commit, String sha, String message) {
		String author = commit.getAuthor();
		if (author == null || author.isBlank() || author.equalsIgnoreCase(event.getSender()))
			return POSTS.commitBySender(sha, commit.getUrl(), message);

		return super.commit(event, commit, sha, message);
	}
}
